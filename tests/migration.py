"""Run after the IntelliJ fixture. Emit an offline sample from the real PSI graph."""
from pathlib import Path
import json
from zipfile import ZipFile
from xml.etree import ElementTree
from playwright.sync_api import sync_playwright,expect

out=Path('test-output')
out.mkdir(exist_ok=True)
data=json.loads(Path('intellij/build/migration.json').read_text())
commits=Path('demo/target/codeatlas-commits.json')
if commits.exists():
    data['commits']=json.loads(commits.read_text())
data['title']='Vertragsmigration'
html=Path('viewer.html').read_text()
scripts='\n'.join(Path('migration-'+x+'.js').read_text() for x in ('data','export','ui'))
html=html.replace('<!--MIGRATION_STYLE-->','<style>'+Path('migration.css').read_text()+'</style>')
html=html.replace('<!--ELK-->','<script>'+Path('intellij/src/main/resources/elk/elk.bundled.js').read_text()+'</script>')
html=html.replace('/*MIGRATION_UI*/',scripts).replace('/*GRAPH*/',json.dumps(data).replace('<',r'\u003c'))
sample=out/'Migration.html'
sample.write_text(html)
with sync_playwright() as pw:
    browser=pw.chromium.launch()
    page=browser.new_page(offline=True,viewport=dict(width=1560,height=950))
    page.set_default_timeout(3000)
    page.on('pageerror',lambda e: print(e))
    page.goto(sample.resolve().as_uri())
    def tab(name):
        page.locator('#consult nav').get_by_text(name,exact=True).click()
    def mapping():
        tab('Mapping')
        page.locator('#consult .bar input').fill('insuredSum')
        page.locator('#consult tbody tr').first.click()
    tab('Objekte')
    page.locator('#consult .bar input').fill('Deckung')
    page.locator('#consult tbody tr').first.click()
    tab('Regeln')
    page.locator('#consult .bar input').fill('CoverageTypeRule')
    page.locator('#consult tbody tr').first.click()
    expect(page.locator('#consult .side')).to_contain_text('LIABILITY')
    mapping()
    expect(page.locator('#consult .side')).to_contain_text('HostDeckung.sumCents')
    expect(page.locator('#consult .side')).to_contain_text('parts.get(1)')
    if commits.exists():
        expect(page.locator('#consult .side')).to_contain_text('25000.00')
    if commits.exists():
        page.locator('#consult .side summary').first.click()
    page.screenshot(path=out/'Mapping.png')
    for button,ext in [('Excel','xlsx'),('Markdown','md')]:
        with page.expect_download() as download:
            page.locator('#consult header').get_by_text(button,exact=True).click()
        download.value.save_as(out/('Spezifikation.'+ext))
    with ZipFile(out/'Spezifikation.xlsx') as z:
        assert len([n for n in z.namelist() if '/worksheets/' in n])==13
        for n in z.namelist():
            ElementTree.fromstring(z.read(n))
    assert 'insuredSum' in (out/'Spezifikation.md').read_text()
    page.get_by_label('Entscheidung',exact=True).fill('Eingabe prüfen')
    page.reload()
    mapping()
    expect(page.get_by_label('Entscheidung',exact=True)).to_have_value('Eingabe prüfen')
    with page.expect_download() as download:
        page.locator('#consult header').get_by_text('Markdown',exact=True).click()
    assert 'Eingabe prüfen' in download.value.path().read_text()
    tab('Qualität')
    assert page.locator('#consult tbody tr').count()
    tab('Spezifikation')
    page.get_by_text('Vergleichsstand setzen',exact=True).click()
    print('Migration OK')
    browser.close()

