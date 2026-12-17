/* Offline export: no network requests and no third-party dependencies. */
(function (root) {
  'use strict';
  const str = value => value == null ? '' : String(value);
  const list = value => Array.isArray(value) ? value : [];
  const ref = value => str(value) || 'Nicht belegt';
  const specified = value => str(value) || 'Offen – fachlich festzulegen';

  function sections(model) {
    const objects = list(model.objects), rules = list(model.rules);
    const keys=new Map(list(model.rows).map((row,i)=>[row.id,'M-'+String(i+1).padStart(4,'0')]));
    const rows=list(model.rows).map(r=>({...r,id:keys.get(r.id)}));
    return [
      ['Lesehinweise', ['Kategorie', 'Bedeutung'], [
        ['Beobachtet', 'Aus dem Analysemodell übernommene Struktur, SQL, Methoden und Bedingungen. Quellenangaben ermöglichen die Prüfung; Vollständigkeit und Laufzeitverhalten sind damit nicht garantiert.'],
        ['Spezifiziert', 'In der Mappingmatrix eingetragene Vorgaben, Entscheidungen, Kommentare und Testwerte. Ein Eintrag bedeutet keine fachliche Freigabe.'],
        ['Offen', 'Fehlende Angaben sind zu klären. Es werden keine fachlichen Regeln oder Testwerte erfunden.'],
        ['Reihenfolge', 'Die angegebene Schrittreihenfolge entspricht dem Modell; fachliche Abhängigkeiten und Ausführungsreihenfolge sind zu bestätigen.']
      ]],
      ['Objekthandbuch', ['Objekt-ID', 'Objekt (beobachtet)', 'Tabelle', 'Quelle'], objects.map(o => [o.id, o.name, o.table, ref(o.at)])],
      ['Feldkatalog', ['Objekt-ID', 'Feld-ID', 'Feld', 'Typ', 'Spalte', 'Pflicht (beobachtet)', 'Länge', 'Relation', 'Join', 'Ziel', 'Quelle'], objects.flatMap(o => list(o.fields).map(f => [o.id, f.id, f.name, f.type, f.column, f.required, f.length, f.relation, f.join, f.target, ref(f.at || o.at)]))],
      ['Tabellen und Lesezugriffe', ['Methode (beobachtet)', 'SQL (beobachtet)', 'Quelle'], list(model.queries).map(q => [q.method, q.sql, ref(q.at)])],
      ['Relationen und Joins', ['Objekt', 'Tabelle', 'Feld / Spalte', 'Relation (beobachtet)', 'Join (beobachtet)', 'Ziel', 'Quelle'], objects.flatMap(o => list(o.fields).filter(f => f.relation || f.join || f.target).map(f => [o.name, o.table, f.column || f.name, f.relation, f.join, f.target, ref(f.at || o.at)]))],
      ['Mappingmatrix', ['ID', 'Quelle (Analyse)', 'Ziel (Analyse)', 'Regel (Analyse)', 'Quelle (Vorgabe)', 'Ziel (Vorgabe)', 'Regel (Vorgabe)', 'Zielspalte', 'Weitere betroffene Ziele', 'Quell-ID', 'Ziel-ID', 'Methodenbezug', 'Quellenbezug', 'Status', 'Beispiele', 'Kommentar', 'Review'], rows.map(r => [r.id, r.source, r.target, r.rule, r.specifiedSource, r.specifiedTarget, r.specifiedRule, r.column, list(r.impact).join(", "), list(r.sourceIds).join(", "), r.targetField, list(r.methods).join(', '), ref(r.at), r.status, r.examples, r.comment, r.review])],
      ['Geschäftsregeln', ['Regel-ID', 'Name (beobachtet)', 'Methode', 'Bedingung (beobachtet)', 'Ergebnis (beobachtet)', 'Quelle'], rules.flatMap(r => list(r.branches).length ? r.branches.map(b => [r.id, r.name, r.method, b.condition, b.result, ref(b.at || r.at)]) : [[r.id, r.name, r.method, 'Keine Verzweigung erfasst', '', ref(r.at)]])],
      ['Entscheidungskatalog', ['Mapping-ID', 'Quelle → Ziel', 'Entscheidung (spezifiziert)', 'Status', 'Review'], rows.map(r => [r.id, str(r.source) + ' → ' + str(r.target), specified(r.decision), r.status, r.review])],
      ['Verarbeitungsreihenfolge', ['Position im Modell', 'Schritt (beobachtet)', 'Reader', 'Processor', 'Writer'], list(model.steps).map((s, i) => [i + 1, s.name, s.reader, s.processor, s.writer])],
      ['Ausnahmen und Sonderfälle', ['Regel-ID', 'Bedingung (beobachtet)', 'Ergebnis (beobachtet)', 'Quelle', 'Einordnung'], rules.flatMap(r => list(r.branches).map(b => [r.id, b.condition, b.result, ref(b.at || r.at), 'Kandidat für Sonderfall; fachliche Einordnung offen']))],
      ['Workshopfragen', ['Mapping-ID', 'Frage (spezifiziert / offen)', 'Kontext'], rows.map(r => [r.id, r.question || 'Sind Mapping, Sonderfälle und Zielwerte fachlich bestätigt?', str(r.source) + ' → ' + str(r.target)])],
      ['Abnahmetests', ['Mapping-ID', 'Eingabewerte (spezifiziert)', 'Erwartete Werte (spezifiziert)', 'Beispiele', 'Testreife', 'Review'], rows.map(r => [r.id, specified(r.input), specified(r.expected), r.examples, r.input && r.expected ? 'Testentwurf – fachliche Prüfung erforderlich' : 'Offen – Eingabe und/oder Erwartung fehlen', r.review])],
      ['Risiken und Lücken', ['Schweregrad', 'Titel', 'Detail', 'Mapping-ID'], list(model.gaps).map(g => [g.severity, g.title, g.detail, keys.get(g.rowId)||g.rowId])]
    ];
  }

  const md = value => str(value).replace(/\\/g, '\\\\').replace(/\|/g, '\\|').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/\r?\n/g, '<br>');
  function markdown(data) {
    return '# Migrationsspezifikation\n\n' + data.map(([title, headers, rows]) => '## ' + title + '\n\n' + (rows.length ? '| ' + headers.map(md).join(' | ') + ' |\n| ' + headers.map(() => '---').join(' | ') + ' |\n' + rows.map(row => '| ' + row.map(md).join(' | ') + ' |').join('\n') : '_Keine Angaben im Modell._')).join('\n\n') + '\n';
  }

  const xml = value => str(value).replace(/[\x00-\x08\x0B\x0C\x0E-\x1F]/g, '').replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;').replace(/'/g, '&apos;');
  function column(n) {
    let result = '';
    for (n++; n; n = Math.floor((n - 1) / 26)) result = String.fromCharCode(65 + (n - 1) % 26) + result;
    return result;
  }

  // ZIP method 0 (stored), UTF-8 filenames, CRC32 and central directory.
  function zip(files) {
    const encode = new TextEncoder(), chunks = [], entries = [];
    let offset = 0;
    const crc = bytes => {
      let c = 0xffffffff;
      for (const byte of bytes) {
        c ^= byte;
        for (let k = 0; k < 8; k++) c = (c >>> 1) ^ ((c & 1) ? 0xedb88320 : 0);
      }
      return (c ^ 0xffffffff) >>> 0;
    };
    const header = (size, values) => {
      const bytes = new Uint8Array(size), view = new DataView(bytes.buffer);
      values.forEach(([at, value, width]) => width === 2 ? view.setUint16(at, value, true) : view.setUint32(at, value, true));
      return bytes;
    };
    for (const [path, content] of files) {
      const name = encode.encode(path), bytes = encode.encode(content), checksum = crc(bytes);
      const local = header(30, [[0, 0x04034b50], [4, 20, 2], [6, 0x800, 2], [12, 33, 2], [14, checksum], [18, bytes.length], [22, bytes.length], [26, name.length, 2]]);
      chunks.push(local, name, bytes);
      entries.push(header(46, [[0, 0x02014b50], [4, 20, 2], [6, 20, 2], [8, 0x800, 2], [14, 33, 2], [16, checksum], [20, bytes.length], [24, bytes.length], [28, name.length, 2], [42, offset]]), name);
      offset += local.length + name.length + bytes.length;
    }
    const directorySize = entries.reduce((n, entry) => n + entry.length, 0);
    return [...chunks, ...entries, header(22, [[0, 0x06054b50], [8, files.length, 2], [10, files.length, 2], [12, directorySize], [16, offset]])];
  }

  function workbook(data) {
    const ns = 'http://schemas.openxmlformats.org/spreadsheetml/2006/main';
    const rel = 'http://schemas.openxmlformats.org/package/2006/relationships';
    const prefix = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>';
    const files = [
      ['[Content_Types].xml', prefix + '<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>' + data.map((_, i) => '<Override PartName="/xl/worksheets/sheet' + (i + 1) + '.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>').join('') + '</Types>'],
      ['_rels/.rels', prefix + '<Relationships xmlns="' + rel + '"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>'],
      ['xl/workbook.xml', prefix + '<workbook xmlns="' + ns + '" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets>' + data.map(([title], i) => '<sheet name="' + xml(title.slice(0, 31)) + '" sheetId="' + (i + 1) + '" r:id="rId' + (i + 1) + '"/>').join('') + '</sheets></workbook>'],
      ['xl/_rels/workbook.xml.rels', prefix + '<Relationships xmlns="' + rel + '">' + data.map((_, i) => '<Relationship Id="rId' + (i + 1) + '" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet' + (i + 1) + '.xml"/>').join('') + '</Relationships>']
    ];
    data.forEach(([, headers, rows], i) => {
      const all = [headers, ...rows];
      files.push(['xl/worksheets/sheet' + (i + 1) + '.xml', prefix + '<worksheet xmlns="' + ns + '"><sheetViews><sheetView workbookViewId="0"><pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews><cols>' + headers.map((_,c)=>'<col min="'+(c+1)+'" max="'+(c+1)+'" width="'+Math.min(65,Math.max(16,...all.slice(0,200).map(a=>str(a[c]).length+3)))+'" customWidth="1"/>').join('') + '</cols><sheetData>' + all.map((row, r) => '<row r="' + (r + 1) + '">' + row.map((value, c) => '<c r="' + column(c) + (r + 1) + '" t="inlineStr"><is><t xml:space="preserve">' + xml(str(value).slice(0,32767)) + '</t></is></c>').join('') + '</row>').join('') + '</sheetData><autoFilter ref="A1:' + column(headers.length - 1) + all.length + '"/></worksheet>']);
    });
    return new Blob(zip(files), { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' });
  }

  function migrationExport(model, format) {
    if (format !== 'md' && format !== 'xlsx') throw new Error('Unbekanntes Exportformat: ' + format);
    const data = sections(model || {});
    return format === 'md' ? new Blob([markdown(data)], { type: 'text/markdown;charset=utf-8' }) : workbook(data);
  }
  root.migrationExport = migrationExport;
  if (typeof module !== 'undefined' && module.exports) module.exports = migrationExport;
})(typeof globalThis !== 'undefined' ? globalThis : window);
