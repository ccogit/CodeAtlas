from pathlib import Path
import json
from playwright.sync_api import sync_playwright, expect
f='m:p.HostDeckung#sumCent'
nodes=[dict(id=f,field=f,kind='field',label='sumCent',at='Host.java:1')]+[dict(id='v'+str(i),kind='READ',label='sumCent',field=f,at='Host.java:'+str(i)) for i in range(15012)]
nodes.extend([dict(id='a',kind='PARAM',label='input',at='A:1'),dict(id='b',kind='WRITE',label='output',at='B:1')])
g=dict(view='flow',focus=f,nodes=nodes,edges=[dict(a='a',b='v789',kind='READ'),dict(a='v789',b='b',kind='WRITE')],diagnostics=[])
out=Path('test-output/large.html')
out.parent.mkdir(exist_ok=True)
out.write_text(Path('viewer.html').read_text().replace('<!--ELK-->','<script>'+Path('intellij/src/main/resources/elk/elk.bundled.js').read_text()+'</script>').replace('/*GRAPH*/',json.dumps(g)))
with sync_playwright() as pw:
 b=pw.chromium.launch()
 p=b.new_page(offline=True,viewport=dict(width=1800,height=650))
 p.on('pageerror',lambda e: print(e))
 p.goto(out.resolve().as_uri()+'#embedded')
 p.wait_for_selector('svg g',timeout=4000)
 print(p.inner_text('#count'),p.locator('svg g').nth(0).bounding_box(),p.locator('.edge').first.get_attribute('d'))
 assert p.locator('svg g').count()==3 and p.locator('svg g').first.bounding_box()['width']>150
 assert ' L' in p.locator('.edge').first.get_attribute('d')
 p.click('#downstream')
 expect(p.locator('svg g')).to_have_count(2,timeout=3000)
 assert 'output' in p.text_content('svg')
 trace=Path('intellij/build/coverage-trace.json')
 if trace.exists():
    report=out.with_name('coverage.html')
    report.write_text(out.read_text().replace(json.dumps(g),trace.read_text()))
    p.goto(report.resolve().as_uri())
    expect(p.locator('svg')).to_contain_text('Deckung.insuredSum')
    expect(p.locator('svg')).to_contain_text('InsuredSumRule.apply')
    expect(p.locator('#panel')).to_contain_text('deckung.insured_sum')
    expect(p.locator('svg')).to_contain_text('Komma 2 nach links')
    if json.loads(trace.read_text()).get('commits'):
        expect(p.locator('#batch option')).to_have_count(8)
        expect(p.locator('#batch')).to_contain_text('DECKUNG.VSUM_CT')
        expect(p.locator('#batch')).to_contain_text('Nach Commit neu vorhanden')
        p.locator('#batch select').select_option(index=1)
        expect(p.locator('#batch .confirmed')).to_contain_text('25000.00')
    p.screenshot(path='test-output/coverage.png')
    p.click('#upstream')
    expect(p.locator('svg')).to_contain_text('parts.get(1)')
 b.close()
