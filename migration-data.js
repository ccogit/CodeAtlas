function migrationData(data) {
  const {objects = [], queries = [], rules = []} = data.migration || {};
  const graphNodes = data.nodes || [];
  const nodes = new Map(graphNodes.map(node => [node.id, node]));
  const fields = new Map();
  for (const object of objects) {
    for (const field of object.fields || []) fields.set(field.id, {field, object});
  }
  const databaseColumns = new Map(graphNodes.filter(node => node.kind === 'DB' && node.field)
    .map(node => [node.field, node.label]));
  const column = id => {
    const metadata = fields.get(id);
    const declared = metadata?.field.column;
    return data.columns?.[id] || databaseColumns.get(id) ||
      (declared ? [metadata.object.schema, metadata.object.table, declared].filter(Boolean).join('.') : '');
  };
  const shortField = id => id.replace(/^.*:/, '').replace(/^.*\.(?=[^.#]+#)/, '').replace('#', '.');
  const testFile = at => /(?:^|[/\\])(?:src[/\\]test|tests?)[/\\]/i.test(at || '');
  const ruleIndex = new Map(rules.filter(rule => rule.method).map(rule => [rule.method, rule]));
  const incoming = new Map();
  const calls = new Map();
  function append(index, key, value) {
    if (!index.has(key)) index.set(key, []);
    index.get(key).push(value);
  }
  for (const edge of data.edges || []) {
    if (edge.kind === 'CALLS') append(calls, edge.a, edge.b);
    if (['CALLS', 'DEPENDS_ON', 'MODULE', 'DECLARES'].includes(edge.kind)) continue;
    if (nodes.has(edge.a) && nodes.has(edge.b)) append(incoming, edge.b, edge.a);
  }

  const testedMethods = new Set(graphNodes.filter(node => node.kind === 'method' && testFile(node.at)).map(node => node.id));
  const testQueue = [...testedMethods];
  for (const method of testQueue) {
    for (const called of calls.get(method) || []) {
      if (testedMethods.has(called)) continue;
      testedMethods.add(called);
      testQueue.push(called);
    }
  }

  const mappings = new Map();
  const decodings = new Map();
  const steps = (data.steps || []).map(step => ({...step, sourceWrites: new Map()}));
  for (const step of steps) {
    for (const method of step.mapping || []) append(mappings, method, step);
    for (const method of step.decoding || []) append(decodings, method, step);
  }
  const writes = graphNodes.filter(node => node.kind === 'WRITE' && node.field && !testFile(node.at));
  for (const write of writes) {
    for (const step of decodings.get(write.method) || []) append(step.sourceWrites, write.field, write);
  }

  function upstream(write, step) {
    const sources = new Map();
    const operations = new Set();
    const methods = new Set();
    const constants = new Set();
    const unknown = new Set();
    const pending = [write.id];
    const seen = new Set();
    let alternative = false;
    for (const id of pending) {
      if (seen.has(id)) continue;
      seen.add(id);
      const node = nodes.get(id);
      if (node.method) methods.add(node.method);
      const parents = incoming.get(id) || [];
      if (node.kind === 'HTTP' || (node.kind === 'READ' && !parents.length)) {
        sources.set(node.field || id, node);
        const decoder = step?.sourceWrites.get(node.field)?.[0];
        if (decoder?.method) methods.add(decoder.method);
        continue;
      }
      if (node.kind === 'CONST') constants.add(node.label);
      if (['SELECT', 'TRANSFORM'].includes(node.kind)) operations.add(node.label);
      if (node.kind === 'POSSIBLE') alternative = true;
      if ((node.kind === 'UNKNOWN' || !parents.length) && !['CONST', 'NEW'].includes(node.kind)) {
        unknown.add(node.kind === 'UNKNOWN' ? node.label : node.at || node.label);
      }
      pending.push(...parents);
    }
    return {sources, operations, methods, constants, unknown, alternative};
  }

  const inputs=new Map();
  for(const entry of data.migration?.inputs||[])append(inputs,entry.field,entry);
  const observations = new Map();
  const observationKey = (step, target, col) => JSON.stringify([step, target, col]);
  for (const commit of data.commits || []) {
    append(observations, observationKey(commit.step, commit.target, commit.column), commit);
  }
  const hasPersistentTargets = writes.some(node => column(node.field))
    || [...fields.values()].some(({object}) => object.table);
  const targets = new Set();
  const consumed = new Set();
  const variants = new Map();
  for (const write of writes) {
    const scenarios = mappings.get(write.method) || [];
    if (!scenarios.length && decodings.has(write.method)) continue;
    const mapping = fields.get(write.field);
    if (hasPersistentTargets && !column(write.field) && !mapping?.object.table && !scenarios.length) continue;
    targets.add(write.field);
    for (const step of scenarios.length ? scenarios : [null]) {
      const trace = upstream(write, step);
      const sourceIds = [...trace.sources.keys()].sort();
      const rulesInPath = [...trace.methods].map(method => ruleIndex.get(method)).filter(Boolean);
      const signature = [sourceIds, [...trace.operations].sort(), rulesInPath.map(rule => rule.id).sort(),
        [...trace.constants].sort(), trace.alternative];
      const id = JSON.stringify([write.field, step?.name || '', ...signature]);
      const old = variants.get(id);
      if (old && old.unknown.size <= trace.unknown.size) {
        for (const method of trace.methods) old.methods.add(method);
        continue;
      }
      if (old) for (const method of old.methods) trace.methods.add(method);
      variants.set(id, {id, write, step, sourceIds, rulesInPath, ...trace});
    }
  }

  const rows = [];
  const gaps = [];
  const targetRows = new Map();
  const knownSites = new Set();
  const siteKey = trace => JSON.stringify([trace.write.field, trace.step?.name, trace.write.at]);
  for (const trace of variants.values()) {
    if (trace.sourceIds.length) knownSites.add(siteKey(trace));
  }
  function gap(row, severity, title, detail) {
    gaps.push({severity, title, detail, rowId: row.id});
  }
  for (const trace of variants.values()) {
    const {id, write, step, sourceIds, rulesInPath, sources, operations, methods, constants, unknown, alternative} = trace;
    if (!sourceIds.length && unknown.size && knownSites.has(siteKey(trace))) continue;
    const col = column(write.field);
    const {field} = fields.get(write.field) || {};
    const observedFieldIds = new Set(sourceIds.filter(sourceId => step?.sourceWrites.has(sourceId))
      .map(sourceId => sourceId.replace(/^.*:/, '')));
    const commits = step ? (observations.get(observationKey(step.name, write.field.replace(/^.*:/, ''), col)) || [])
      .filter(commit => observedFieldIds.has(commit.source)) : [];
    const origins = new Map();
    for (const commit of commits) {
      if (!commit.origin) continue;
      if (!origins.has(commit.source)) origins.set(commit.source, new Set());
      origins.get(commit.source).add(commit.origin.replace(/ · Zeile \d+$/, ''));
    }
    const readSites=sourceIds.flatMap(id=>(inputs.get(id)||[]).filter(site=>step?.decoding.includes(site.method)));
    const source = sourceIds.map(sourceId => {
      consumed.add(sourceId);
      const node = sources.get(sourceId);
      const origin = origins.get(sourceId.replace(/^.*:/, ''));
      const label = node.kind === 'HTTP' ? node.label : shortField(sourceId);
      const hints=[...new Set(readSites.filter(x=>x.field===sourceId&&x.hint).map(x=>x.hint))];
      if(!origin?.size && hints.length===1)return label+' · '+hints[0]+' (Kommentar)';
      return origin?.size ? [...origin].join(' / ') + ' (' + label + ')' : label;
    }).join(' + ');
    const namedRules = [...new Set(rulesInPath.map(rule => rule.name))];
    const operationLabels = [...operations];
    const examples = [...new Set(commits.map(commit => {
      const states = {INSERTED: 'neu gespeichert', PRESENT: 'vorhanden', MISMATCH: 'Abweichung',
        MISSING: 'fehlt', AMBIGUOUS: 'mehrdeutig', UNVERIFIED: 'ungeprüft'};
      return [commit.key, commit.origin, [commit.input, commit.expected].filter(value => value != null).join(' → '),
        commit.stored != null && 'DB ' + commit.stored, states[commit.status]].filter(Boolean).join(' · ');
    }))];
    const divergence = commits.some(commit => ['MISSING', 'MISMATCH', 'AMBIGUOUS'].includes(commit.status));
    const testSubjects = rulesInPath.length ? rulesInPath.map(rule => rule.method) : [write.method];
    const testHint = testSubjects.some(method => testedMethods.has(method));
    const testComplete = testSubjects.every(method => testedMethods.has(method));
    const row = {
      id, source: source || (constants.size && !unknown.size ? 'Konstante im Code' : 'Quelle offen'),
      target: shortField(write.field), rule: [...namedRules, ...operationLabels].join(' · ') ||
        (alternative ? 'Bedingte Zuweisung' : source ? 'Zuweisung' : '—'),
      at: write.at || field?.at || '', sourceId: sources.get(sourceIds[0])?.id || '', targetId: write.id,
      sourceIds, targetField: write.field, methods: [...methods], column: col, step: step?.name || '',
      status: divergence ? 'Abweichung' : commits.some(commit => ['INSERTED', 'PRESENT'].includes(commit.status)) ? 'Laufzeitbeleg' :
        (unknown.size ? 'Offen' : 'Statisch'),
      readSites, examples: examples.join(' | '), evidence:commits, testHint,
      ruleIds: rulesInPath.map(rule => rule.id)
    };
    rows.push(row);
    append(targetRows, JSON.stringify([write.field, row.step]), row);
    if (unknown.size) {
      gap(row, field?.required && !sourceIds.length ? 'warning' : 'info', 'Quellpfad offen',
        row.target + ' · ' + [...unknown].slice(0, 3).join(' · '));
    }
    const branchResults = rulesInPath.flatMap(rule => rule.branches || []);
    if (field?.required && branchResults.some(branch => /^\s*(?:return\s+)?null\s*;?\s*$/.test(branch.result))) {
      gap(row, 'warning', 'Pflichtfeld und Null-Zweig', row.target + ' · Relevanz des Null-Zweigs im Zielpfad klären.');
    }
    if (Number(field?.length) > 0) {
      const storedTooLong = commits.some(commit => commit.expected != null && [...String(commit.expected)].length > field.length);
      const sourceTooLong = sourceIds.some(sourceId => Number(fields.get(sourceId)?.field.length) > Number(field.length));
      if (storedTooLong || sourceTooLong) {
        gap(row, 'warning', 'Ziellänge prüfen', row.target + ' · Maximale deklarierte Länge ' + field.length +
          (storedTooLong ? ', ein Sollwert im Laufzeitbeleg ist länger.' : ', ein Quellfeld erlaubt längere Werte.'));
      }
    }
    if (divergence) {
      gap(row, 'error', 'Abweichung im Laufzeitbeleg', row.target + ' · ' + row.examples);
    }
    if (constants.size && (sourceIds.length === 0 || alternative ||
        branchResults.some(branch => /\b(default|else|sonst)\b/i.test(branch.condition)))) {
      gap(row, 'info', 'Konstante oder Standardwert', row.target + ' · Gültigkeit für leere und unbekannte Eingaben prüfen.');
    }
    const sourceIsMany = sourceIds.some(sourceId => /:n$|:m$/.test(fields.get(sourceId)?.field.relation || ''));
    if (sourceIsMany && !/:n$|:m$/.test(field?.relation || '')) {
      gap(row, 'warning', 'Kardinalität prüfen', row.target + ' · Eine Quellbeziehung enthält mehrere Elemente. Auswahl, Aufteilung oder Aggregation klären.');
    }
    if (!testComplete) {
      gap(row, 'info', 'Testbezug offen', row.target + ' · Im Aufrufgraphen fehlt ein Testbezug für ' +
        (testHint ? 'einen Teil der beteiligten Regeln.' : 'diesen Schreibpfad.'));
    }
  }

  for (const group of targetRows.values()) {
    const sourceGroups = new Set(group.filter(row => row.sourceIds.length).map(row => JSON.stringify(row.sourceIds)));
    if (sourceGroups.size > 1) {
      gap(group[0], 'warning', 'Mehrere Quellzuordnungen', group[0].target +
        ' · Fälle abgrenzen und die Reihenfolge der Zuweisungen prüfen.');
    } else if (group.filter(row => row.sourceIds.length).length > 1) {
      gap(group[0], 'info', 'Mehrere Regelpfade', group[0].target + ' · Bedingungen und Vorrang der Regeln klären.');
    }
  }
  for (const [id, {field, object}] of fields) {
    if (!object.table) continue;
    if (!targets.has(id) && !field.generated && (field.required || field.relation || field.column)) {
      const row = {
        id: JSON.stringify([id, 'unmapped']), source: 'Quelle offen', target: shortField(id), rule: '—',
        at: field.at || object.at || '', sourceId: '', targetId: id, sourceIds: [], targetField: id,
        methods: [], column: column(id), step: '', status: 'Offen', examples: ''
      };
      rows.push(row);
      gap(row, field.required ? 'warning' : 'info', field.required ? 'Pflichtfeld ohne gefundenen Schreibpfad' : field.relation ? 'Beziehung ohne gefundenen Schreibpfad' : 'Spalte ohne gefundenen Schreibpfad',
        row.target + ' · Zuweisung, generierte Werte und Framework-Aufrufe prüfen.');
    }
    if (field.relation && !field.target) {
      gap({id: ''}, 'info', 'Kardinalität prüfen', shortField(id) + ' · Zieltyp der Beziehung ist offen.');
    }
  }

  const sourceCandidates = new Set();
  for (const step of steps) {
    for (const id of step.sourceWrites.keys()) sourceCandidates.add(id);
  }
  for (const node of graphNodes) {
    if (node.kind === 'HTTP' && node.field) sourceCandidates.add(node.field);
  }
  for (const id of sourceCandidates) {
    if (consumed.has(id) || targets.has(id)) continue;
    const row = {
      id: JSON.stringify([id, 'unused']), source: shortField(id), target: '—', rule: '—',
      at: nodes.get(id)?.at || '', sourceId: id, targetId: '', sourceIds: [id], targetField: '',
      methods: [], column: '', step: '', status: 'Ohne Zielzuordnung', examples: ''
    };
    rows.push(row);
    gap(row, 'info', 'Quellfeld ohne gefundenes Ziel', row.source + ' · Filter, Schlüssel und indirekte Nutzung prüfen.');
  }

  // Compare only branches participating in assignments to the same target.
  for(const group of targetRows.values()){
    const observed=new Map();
    for(const row of group)for(const id of row.ruleIds||[]){
      const rule=ruleIndex.get(id);
      for(const b of rule?.branches||[]){
        if(!b.condition || b.kind!=='return')continue;
        const key=JSON.stringify([row.sourceIds,b.condition.trim()]);
        const prev=observed.get(key);
        if(prev && prev.result!==b.result && prev.at!==b.at)
          gap(row,'warning','Abweichende Regelzweige',row.target+' · '+b.condition+' · '+prev.result+' ('+prev.at+') / '+b.result+' ('+b.at+')');
        observed.set(key,b);
      }
    }
  }

  const impact = new Map();
  for (const row of rows) {
    if (!row.targetField) continue;
    for (const sourceId of row.sourceIds) {
      if (!impact.has(sourceId)) impact.set(sourceId, new Set());
      impact.get(sourceId).add(row.target);
    }
  }
  for (const row of rows) {
    row.impact = [...new Set(row.sourceIds.flatMap(sourceId => [...(impact.get(sourceId) || [])]))];
  }
  // Keep the consultant's decision across code changes when the field pair remains unambiguous.
  const stable=r=>JSON.stringify([r.targetField,r.step,r.sourceIds]);
  const counts=new Map();
  for(const r of rows)counts.set(stable(r),(counts.get(stable(r))||0)+1);
  const remap=new Map();
  for(const r of rows)if(r.targetField && r.sourceIds.length && counts.get(stable(r))===1){
    remap.set(r.id,stable(r));r.id=stable(r);
  }
  for(const g of gaps)g.rowId=remap.get(g.rowId)||g.rowId;
  rows.sort((a, b) => a.target.localeCompare(b.target, 'de') || a.source.localeCompare(b.source, 'de'));
  return {rows, gaps, objects, queries, rules};
}
