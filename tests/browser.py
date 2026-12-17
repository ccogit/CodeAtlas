from pathlib import Path
from playwright.sync_api import sync_playwright

with sync_playwright() as pw:
    browser = pw.chromium.launch()
    page = browser.new_page(viewport={'width':1360,'height':860},offline=True)
    errors = []
    page.on('pageerror',lambda e: errors.append(str(e)))
    page.set_default_timeout(2500)
    page.goto(Path('test-output/report.html').resolve().as_uri())
    assert page.locator('svg g').count()==3,errors
    page.locator('#search').fill('RegisterRequest#email')
    page.locator('#results button').first.click()
    page.click('#downstream')
    assert page.locator('g[aria-label="Audit.write"]').count()==1
    assert page.locator('g[aria-label="customers.email_address"]').count()==1
    page.click('#path')
    page.click('#fit')
    page.locator('g[aria-label="customers.email_address"]').click()
    assert page.locator('g[aria-label="Audit.write"]').count()==0
    page.click('#link')
    page.reload()
    assert page.locator('g[aria-label="customers.email_address"]').count()==1
    page.click('#theme')
    with page.expect_download() as downloaded:
        page.click('#save')
    assert 'customers.email_address' in downloaded.value.path().read_text(encoding='utf-8')
    page.goto(Path('test-output/flow.html').resolve().as_uri())
    page.click('#fit')
    page.locator('g[aria-label="customers.email_address"]').click()
    page.click('#upstream')
    assert page.locator('g[aria-label="JSON · email"]').count()==1
    assert page.locator('g[aria-label="Audit.write"]').count()==0
    assert not errors,errors
    browser.close()
    print('Browser OK')
