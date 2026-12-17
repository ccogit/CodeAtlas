/*ATLAS_EDITS*/
;(()=>{
 if(!data.migration)return;
 const root=elem(document.body,'div','');root.id='consult';
 const key='codeatlas-migration-v1-'+data.workspace;
 let state={version:1,edits:{},manual:[],history:[]}, tab='Übersicht', query='', filter='', pageNo=0;
 const props=['decision','question','comment','input','expected','review','specifiedSource','specifiedTarget','specifiedRule'];
 const note=(p,t)=>elem(p,'small',t);
 const box=(p,c)=>{const d=elem(p,'div','');d.className=c;return d};
 const btn=(p,label,fn)=>elem(p,'button',label,fn);
 const head=elem(root,'header','');
 elem(head,'strong','CodeAtlas'); note(head,'Migration  /  '+data.title);
 const message=note(head,'');message.className='push';
 const nav=elem(root,'nav',''), bar=box(root,'bar'), body=box(root,'body'), page=box(body,'page'), side=box(body,'side');
 const tabs=['Übersicht','Objekte','Lesezugriffe','Mapping','Regeln','Qualität','Spezifikation'];
 const model=Object.assign(migrationData(data),{steps:data.steps||[]});
 const fieldNames=new Map(model.objects.flatMap(o=>o.fields.map(f=>[f.id,o.name+'.'+f.name])));
 for(const site of data.migration.inputs||[]){
  if(!data.steps?.some(step=>step.decoding.includes(site.method)))continue;
  model.queries.push({kind:'Decoder',sql:site.expression+' → '+fieldNames.get(site.field)+(site.hint?' · Kommentar '+site.hint:''),method:site.method,at:site.at});
 }
 const byId=new Map(model.objects.map(o=>[o.id,o]));
 const names=new Map(model.rules.map(r=>[r.method,r.name]));
 function loadState(x){
  if(x.version!==1||!Array.isArray(x.manual)||!Array.isArray(x.history)||!x.edits||typeof x.edits!=='object')throw Error('Unbekanntes Format');
  for(const r of x.manual)if(typeof r.id!=='string'||!r.id.startsWith('manual:')||typeof r.source!=='string'||typeof r.target!=='string')throw Error('Ungültiges Mapping');
  for(const [id,e] of Object.entries(x.edits))if(!e||Object.keys(e).some(k=>!props.includes(k)||typeof e[k]!=='string'))throw Error('Ungültige Entscheidung');
  return x;
 }
 try{const saved=window.atlasSave?window.atlasEdits:localStorage.getItem(key);if(saved)state=loadState(JSON.parse(saved))}
 catch{message.textContent='Kein lokaler Speicher · JSON verwenden'}
 function save(){
  try{
   if(window.atlasSave)window.atlasSave(JSON.stringify(state));else localStorage.setItem(key,JSON.stringify(state));
   message.textContent='Lokal gespeichert · '+new Date().toLocaleTimeString('de');
  }catch{message.textContent='Speichern fehlgeschlagen · JSON sichern'}
 }
 const all=()=>model.rows.concat(state.manual);
 const row=r=>({...r,...state.edits[r.id]});
 function change(r,k,value){
  const edits=state.edits[r.id]??={};
  if(edits[k]===value)return;
  state.history.push({id:r.id,k,value,at:new Date().toISOString()});edits[k]=value;save()
 }
 function download(blob,name){
  const a=document.createElement('a');a.href=URL.createObjectURL(blob);a.download=name;a.click();setTimeout(()=>URL.revokeObjectURL(a.href),30000)
 }
 function snapshot(){
  return Object.fromEntries(model.rows.map(r=>[r.id,[r.source,r.target,r.rule,r.column,r.methods?.map(m=>ruleIndex.get(m)?.branches?.map(b=>[b.condition,b.result]))]]))
 }
 const ruleIndex=new Map(model.rules.map(r=>[r.method,r]));
 function issues(){
  const gaps=model.gaps.slice(), prev=state.baseline;
  if(prev){
   const now=snapshot();
   for(const id of new Set([...Object.keys(prev),...Object.keys(now)])){
    if(JSON.stringify(now[id])===JSON.stringify(prev[id]))continue;
    const r=now[id]||prev[id];
    gaps.push({rowId:id,severity:'warning',title:!now[id]?'Mapping entfallen':!prev[id]?'Neues Mapping':'Verarbeitung geändert',detail:r[0]+' → '+r[1]});
   }
  }
  const ids=new Set(all().map(r=>r.id));
  for(const [id,e] of Object.entries(state.edits))if(!ids.has(id))gaps.push({rowId:id,severity:'warning',title:'Entscheidung ohne aktuelles Mapping',detail:id+' · '+Object.values(e).join(' · ')});
  for(const r of all().map(row)){
   if(r.question)gaps.push({rowId:r.id,severity:'info',title:'Workshopfrage',detail:r.question});
   if(r.decision && !r.expected)gaps.push({rowId:r.id,severity:'info',title:'Sollwert fehlt',detail:r.target});
  }
  return gaps;
 }
 function exportFile(fmt){
  const m={...model,rows:all().map(row),gaps:issues()};
  download(window.migrationExport(m,fmt),'Migrationsspezifikation.'+fmt);
 }
 btn(head,'Excel',()=>exportFile('xlsx'));btn(head,'Markdown',()=>exportFile('md'));
 function close(){root.hidden=true}
 btn(head,'Code-Explorer',close);
 btn(document.querySelector('header'),'Migration',()=>{root.hidden=false;draw()});
 document.addEventListener('keydown',e=>{if(!root.hidden)e.stopImmediatePropagation()},true);
 function go(t,q='',f=''){tab=t;query=q;filter=f;pageNo=0;draw()}
 for(const t of tabs)btn(nav,t,()=>go(t));
 function openCode(p,id,label){
  if(nodes.has(id))btn(p,label,()=>{close();pick(id)})
 }
 function choose(p,vals,value,fn){
  const s=elem(p,'select','');
  for(const v of vals)elem(s,'option',v);
  s.value=value;s.onchange=()=>fn(s.value);return s
 }
 function showDetail(title){
  side.replaceChildren();side.hidden=false;side.scrollTop=0;
  btn(side,'Schließen ×',()=>{side.hidden=true});elem(side,'h2',title)
 }
 function showMapping(r){
  showDetail(r.target+' ← '+r.source);
  const a=row(r);
  box(side,'path').textContent=[r.step,r.column,r.rule].filter(Boolean).join('\n');
  for(const site of r.readSites||[]){
   const link=elem(side,'div','');
   openCode(link,site.method,'Decoder · '+site.expression);
   note(link,site.at);
  }
  if(r.evidence?.length){
   const log=elem(side,'details','');
   elem(log,'summary',r.evidence.length+' Laufzeitwerte · '+r.evidence[0].input+' → '+r.evidence[0].stored);
   table(log,['Schlüssel','Host','DB'],r.evidence.map(e=>[e.key.replaceAll('/',' / '),e.input+' · '+e.origin,e.stored+' · '+({INSERTED:'neu',PRESENT:'vorhanden',MISMATCH:'abweichend',MISSING:'fehlt',AMBIGUOUS:'mehrdeutig'}[e.status]||'ungeprüft')]));
  }
  note(side,r.at||'Eigene Spezifikation');elem(side,'br','');
  openCode(side,r.sourceIds?.[0]||r.sourceId,'Quellfeld');openCode(side,r.targetField||r.targetId,'Zielfeld');
  if(r.impact?.length>1)elem(side,'p','Betroffene Ziele · '+r.impact.join(', '));
  const chips=box(side,'stack');
  for(const m of new Set(r.methods||[]))if(names.has(m))btn(chips,names.get(m),()=>showRule(ruleIndex.get(m)));
  elem(side,'h3','Fachliche Vorgaben');
  const review=elem(side,'label','Bearbeitungsstand');
  choose(review,['Offen','In Klärung','Spezifiziert','Implementiert','Verifiziert'],a.review||'Offen',v=>{change(r,'review',v);paint()});
  for(const [k,l] of Object.entries({specifiedSource:'Quelle / Leseanweisung',specifiedTarget:'Ziel / Schlüssel',specifiedRule:'Regel / Sonderfälle',decision:'Entscheidung',question:'Workshopfrage',comment:'Kommentar',input:'Testeingabe',expected:'Unabhängiger Sollwert'})){
   const t=elem(elem(side,'label',l),'textarea','');t.rows=2;t.value=a[k]||'';
   t.oninput=()=>{(state.edits[r.id]??={})[k]=t.value;save()};
   t.onchange=()=>{state.history.push({id:r.id,k,value:t.value,at:new Date().toISOString()});save();paint()}
  }
  btn(side,'Änderungsverlauf',()=>{
   for(const h of state.history.filter(h=>h.id===r.id).reverse())elem(side,'p',h.at+' · '+h.k+' · '+h.value)
  })
 }
 function showRule(r){
  showDetail(r.name);note(side,r.at);openCode(side,r.method,'Methode öffnen');
  table(side,['Wenn','Dann','Zeile'],r.branches.map(b=>[b.condition||'Immer',b.result,b.at]));
  const hit=all().filter(m=>m.methods?.includes(r.method));
  elem(side,'h3','Betroffene Mappings · '+hit.length);
  for(const m of hit.slice(0,100))btn(side,m.target,()=>showMapping(m))
 }
 function showObject(o){
  showDetail(o.name);note(side,(o.table||'Keine explizite Tabelle')+' · '+o.at);openCode(side,o.id,'Klasse');
  const relations=box(side,'path');
  for(const parent of model.objects)for(const f of parent.fields)if(f.target===o.id)btn(relations,parent.name+' → '+f.relation+' '+o.name,()=>showObject(parent));
  for(const f of o.fields){
   const target=byId.get(f.target);
   if(target)btn(relations,o.name+' → '+f.relation+' '+target.name+(f.join?' · '+f.join:''),()=>showObject(target));
  }
  if(!relations.children.length)relations.textContent='Keine aufgelöste Beziehung';
  for(const f of o.fields){
   const line=elem(side,'section','');
   elem(line,'strong',f.name);elem(line,'p',[f.type,f.column,f.required?'Pflicht':'',f.primaryKey?'Schlüssel':'',f.length?'Länge '+f.length:''].filter(Boolean).join(' · '));
   note(line,f.at);elem(line,'br','');openCode(line,f.id,'Wertfluss');
   for(const r of all().filter(r=>r.targetField===f.id||r.sourceIds?.includes(f.id)))btn(line,r.source+' → '+r.target,()=>showMapping(r))
  }
 }
 function table(p,headers,items,action){
  const t=elem(p,'table',''),tr=elem(elem(t,'thead',''),'tr','');for(const h of headers)elem(tr,'th',h);
  const body=elem(t,'tbody','');
  items.forEach((cols,i)=>{
   const line=elem(body,'tr','');
   for(const c of cols)elem(line,'td',c||'—');
   if(action){line.tabIndex=0;line.onclick=()=>{body.querySelector('.active')?.classList.remove('active');line.classList.add('active');action(i)};
    line.onkeydown=e=>{if(e.key==='Enter')line.click()}}
  });
 }
 function paint(){
  page.replaceChildren();
  const rows=all().map(row), gaps=issues();
  const cards=()=>box(page,'grid');
  function tile(p,count,label,dest,mode=''){
   const t=btn(p,'',()=>go(dest,'',mode));t.className='tile';elem(t,'b',String(count));elem(t,'span',label);
  }
  function browse(headers,items,cols,fn){
   const q=query.toLocaleLowerCase('de');
   const found=items.filter(x=>!q||cols(x).join(' ').toLocaleLowerCase('de').includes(q));
   const part=found.slice(pageNo*75,pageNo*75+75);
   const tools=box(page,'stack');note(tools,found.length+' Treffer');
   if(pageNo)btn(tools,'← Zurück',()=>{pageNo--;paint()});
   if(found.length>75*(pageNo+1))btn(tools,'Weitere →',()=>{pageNo++;paint()});
   if(part.length)table(page,headers,part.map(cols),i=>fn(part[i]));
   else elem(page,'p','Keine passenden Einträge im analysierten Umfang.');
  }
  if(tab==='Übersicht'){
   elem(page,'h1','Migrationsübersicht');
   elem(page,'p','Die Kennzahlen beziehen sich auf die erkannten Zuordnungen. Fachliche Bestätigungen werden separat erfasst.');
   const c=cards();
   tile(c,model.objects.length,'Objekte','Objekte');
   tile(c,rows.length,'Mapping-Zeilen','Mapping');
   tile(c,rows.filter(r=>r.status==='Laufzeitbeleg').length,'Mit Datenbankbeleg','Mapping','Laufzeitbeleg');
   tile(c,gaps.length,'Prüfhinweise','Qualität');
   const progress=elem(page,'section','');elem(progress,'h2','Stand der Spezifikation');
   for(const [label,pred] of [['Entscheidung dokumentiert',r=>r.decision],['Testeingabe und Sollwert',r=>r.input&&r.expected],['Als verifiziert markiert',r=>r.review==='Verifiziert']]){
    const count=rows.filter(pred).length, line=box(progress,'stack');
    const meter=elem(line,'progress','');meter.max=rows.length||1;meter.value=count;
    elem(line,'span',count+' / '+rows.length+' · '+label)
   }
   for(const step of model.steps){
    const sec=elem(page,'section','');elem(sec,'h2',step.name);
    const line=box(sec,'stack');
    for(const id of [step.reader,step.processor,step.writer]){
     if(line.children.length)elem(line,'span','→');
     openCode(line,id,methodName({method:id}))
    }
    note(sec,'Aufrufe im Writer · '+(step.saves.join(', ')||'keine erkannt'));
   }
   const warn=data.diagnostics.filter(d=>d[0]==='Limit');
   if(warn.length)elem(page,'p','Analyse gekürzt. Fehlende Pfade sind möglich.').className='danger';
   elem(page,'h2','Offene Prüfungen');
   table(page,['Priorität','Hinweis','Kontext'],sorted().slice(0,6).map(g=>[level(g),g.title,g.detail]),i=>issue(sorted()[i]));
   btn(page,'Alle Hinweise ansehen',()=>go('Qualität'));return
  }
  function level(g){return ({error:'Hoch',warning:'Mittel',info:'Hinweis'})[g.severity]||'Hinweis'}
  function sorted(){return gaps.slice().sort((a,b)=>['error','warning','info'].indexOf(a.severity)-['error','warning','info'].indexOf(b.severity))}
  function issue(g){const r=rows.find(x=>x.id===g.rowId);if(r)showMapping(r);else{showDetail(g.title);elem(side,'p',g.detail)}}
  if(tab==='Objekte'){
   const sources=new Set(rows.flatMap(r=>r.sourceIds||[])),targets=new Set(rows.map(r=>r.targetField));
   const roles=o=>[o.fields.some(f=>sources.has(f.id))?'Quelle':'',o.table||o.fields.some(f=>targets.has(f.id))?'Ziel':''].filter(Boolean);
   if(!query){
    const sec=elem(page,'section','');
    elem(sec,'h2','Objektaufbau');
    const related=new Set(model.objects.flatMap(o=>o.fields.map(f=>f.target)));
    const roots=model.objects.filter(o=>!related.has(o.id)&&o.fields.some(f=>f.target)&&(!filter||roles(o).includes(filter)));
    const candidates=roots.length?roots:model.objects.filter(o=>o.fields.some(f=>f.target));
    if(candidates.length){
     const tree=box(sec,'tree');let budget=100;
     function branch(o,parent,visited){
      if(--budget<0)return;const line=box(parent,'branch');
      btn(line,o.name+(o.table?' · '+o.table:''),()=>showObject(o));
      if(visited.has(o.id)||visited.size>=6)return;
      const next=new Set([...visited,o.id]);
      for(const f of o.fields)if(byId.has(f.target)){
       const child=box(line,'child');
       note(child,f.name+' · '+f.relation+(f.join?' · '+f.join:''));
       branch(byId.get(f.target),child,next);
      }
     }
     const select=choose(sec,candidates.map(o=>o.name+' · '+o.id),candidates[0].name+' · '+candidates[0].id,()=>{tree.replaceChildren();budget=100;branch(candidates[select.selectedIndex],tree,new Set())});
     sec.insertBefore(select,tree);branch(candidates[0],tree,new Set());
    }else note(sec,'Keine Beziehungen erkannt.');
   }
   browse(['Objekt','Rolle','Tabelle','Beziehungen','Felder'],model.objects.filter(o=>!filter||roles(o).includes(filter)),o=>[o.name,roles(o).join(' / '),o.table,o.fields.filter(f=>f.target).map(f=>f.relation+' '+(byId.get(f.target)?.name||f.name)).join('\n'),o.fields.map(f=>f.name).join(', ')],showObject)
  }else if(tab==='Lesezugriffe'){
   const entries=[...model.queries,...model.objects.flatMap(o=>o.fields.filter(f=>f.join||f.column).map(f=>({kind:f.join?'Join':'Spalte',method:f.id,sql:[o.table,f.column||f.join].filter(Boolean).join('.')+' → '+o.name+'.'+f.name,at:f.at})))];
   browse(['Art','SQL, Dateikopf oder Zuordnung','Fundstelle'],entries,q=>[q.kind,q.sql,q.at],q=>{showDetail(q.kind);elem(side,'code',q.sql);elem(side,'p',q.at);openCode(side,q.method,'Quelltext')})
  }else if(tab==='Mapping'){
   browse(['Quelle','Ziel / Spalte','Verarbeitung','Beleg','Fachlicher Stand'],rows.filter(r=>!filter||[r.review||'Offen',r.status].includes(filter)),r=>[r.specifiedSource||r.source,[r.specifiedTarget||r.target,r.column].filter(Boolean).join('\n'),r.specifiedRule||r.rule,r.status,r.review||'Offen'],showMapping)
  }else if(tab==='Regeln'){
   browse(['Methode','Zweige','Ergebnisse / Ausnahmen','Fundstelle'],model.rules,r=>[r.name,r.branches.length,r.branches.map(b=>b.result).join(' · ').slice(0,250),r.at],showRule)
  }else if(tab==='Qualität'){
   browse(['Priorität','Prüfpunkt','Auswirkung'],sorted().filter(g=>!filter||level(g)===filter),g=>[level(g),g.title,g.detail],issue)
  }else{
   const intro=elem(page,'section','');elem(intro,'h2','Entscheidungen und Abnahmetests');
   elem(intro,'p','Vorgaben bleiben beim erneuten Analysieren erhalten. JSON überträgt den Bearbeitungsstand zwischen Browser und IDE. Excel und Markdown enthalten alle Zeilen.');
   const controls=box(intro,'stack');
   btn(controls,'JSON sichern',()=>download(new Blob([JSON.stringify(state,null,2)],{type:'application/json'}),'CodeAtlas-Entscheidungen.json'));
   const file=elem(controls,'input','');file.type='file';file.accept='.json';file.hidden=true;
   btn(controls,'JSON ergänzen',()=>file.click());
   file.onchange=async()=>{
    try{
     const incoming=loadState(JSON.parse(await file.files[0].text()));
     const ids=new Set(state.manual.map(r=>r.id));
     state.manual.push(...incoming.manual.filter(r=>!ids.has(r.id)));
     for(const [id,e] of Object.entries(incoming.edits))state.edits[id]={...e,...state.edits[id]};
     state.history=state.history.concat(incoming.history);
     state.baseline??=incoming.baseline;save();paint()
    }catch{message.textContent='Ungültige JSON-Datei'}
   };
   btn(controls,'Vergleichsstand setzen',()=>{state.baseline=snapshot();state.date=new Date().toISOString();save();paint()});
   if(state.baseline)note(controls,'Vergleich aktiv · '+(state.date||'importiert')+' · Änderungen unter Qualität');
   browse(['Zielfeld','Entscheidung','Workshopfrage','Eingabe','Sollwert','Stand'],rows,r=>[r.specifiedTarget||r.target,r.decision,r.question,r.input,r.expected,r.review||'Offen'],showMapping)
  }
 }
 function draw(){
  side.hidden=true;bar.replaceChildren();
  for(const b of nav.children)b.classList.toggle('active',b.textContent===tab);
  if(tab!=='Übersicht'){
   const input=elem(bar,'input','');input.placeholder=tab+' durchsuchen';input.value=query;
   input.oninput=()=>{query=input.value;pageNo=0;paint()};
   const opts={Objekte:['Quelle','Ziel'],Mapping:['Offen','In Klärung','Spezifiziert','Implementiert','Verifiziert','Laufzeitbeleg','Abweichung','Ohne Zielzuordnung'],Qualität:['Hoch','Mittel','Hinweis']}[tab];
   if(opts)choose(bar,['Alle',...opts],filter||'Alle',v=>{filter=v==='Alle'?'':v;pageNo=0;paint()});
   if(['Mapping','Spezifikation'].includes(tab))btn(bar,'+ Zuordnung',()=>{
    const r={id:'manual:'+Date.now(),source:'Quelle offen',target:'Ziel offen',status:'Manuell',methods:[],sourceIds:[]};
    state.manual.unshift(r);save();go('Mapping');showMapping(r)
   });
  }
  paint()
 }
 draw();
})();
