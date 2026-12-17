"""Integration tests. Run from repository root with Python 3.10+ and JDK 21."""
import json
import os
from pathlib import Path
import subprocess
import sys
import tempfile


ROOT=Path(__file__).resolve().parents[1]
DEMO=ROOT/'fixtures/customer-flow'
WORK=ROOT/'test-output'
WORK.mkdir(exist_ok=True)
os.chdir(WORK)


def run(*args, fail=False):
    p = subprocess.run([sys.executable,ROOT/'codeatlas',*args],capture_output=True,encoding='utf-8')
    assert (p.returncode!=0)==fail, (p.stdout,p.stderr)
    return p.stdout


def trace(field, direction='downstream', base='.atlas'):
    out=Path(base)/'test.json'
    run('trace','--field',field,'--direction',direction,'--out',out,'--index',base)
    return json.loads(out.read_text(encoding='utf-8'))


def labels(graph):
    return {n['label'] for n in graph['nodes']}


source='api:demo.RegisterRequest#email'
dest='persistence:demo.CustomerEntity#email'
run('scan',DEMO,'--force')
g=Path('.atlas/graph.json')
first=g.read_bytes()
assert 'wiederverwendet' in run('scan',DEMO)
run('scan',DEMO,'--force')
assert first==g.read_bytes()
assert json.loads(run('validate'))['valid']
data=json.loads(first)
assert {(e['a'],e['b']) for e in data['edges'] if e['kind']=='MODULE'}=={('service','api'),('service','persistence')}
assert all('Bedingung' in msg for at,msg in data['diagnostics'])
flow=trace(source)
assert {'trim()','toLowerCase()','mask()','Audit.write','customers.email_address'}<=labels(flow)
assert not any('BillingContact' in n['id'] for n in flow['nodes'])
assert 'Audit.write' not in labels(trace(dest))
up=labels(trace(dest,'upstream'))
assert {'trim()','toLowerCase()','JSON · email'}<=up and 'mask()' not in up
run('trace','--field','email',fail=True)
run('report','--out','report.html')
run('trace','--field',source,'--out','flow.html')
# --open hands the page to the browser without asking for a file name. A recorder replaces the browser.
Path('recorder.py').write_text('import sys;open("opened.txt","w").write(sys.argv[1])')
Path('opened.txt').unlink(missing_ok=True)
os.environ['BROWSER']=f'"{Path(sys.executable).as_posix()}" recorder.py %s'
run('trace','--field',source,'--open')
assert Path('opened.txt').read_text()==Path('.atlas/trace.html').resolve().as_uri()
with tempfile.TemporaryDirectory(dir='.') as folder:
    tmp=Path(folder)
    idx=tmp/'index'
    java=tmp/'Cases.java'
    java.write_text("""
class Cases {
 String first,second,overwritten,copy;
 static class Box {String v;}
 String normalize(String s){ return s.strip(); }
 void execute() {
   Box a=new Box(), b=new Box(), alias=a;
   a.v=normalize(first);
   b.v=normalize(second);
   copy=alias.v;
   String x=first;
   x=second;
   overwritten=x;
 }
}
""")
    run('scan',tmp,'--out',idx)
    assert 'copy' in labels(trace('first',base=idx))
    assert 'overwritten' not in labels(trace('first',base=idx))
    assert 'copy' not in labels(trace('second',base=idx))
    assert 'overwritten' in labels(trace('second',base=idx))
    (idx/'graph.json').write_text('{}')
    run('validate','--index',idx,fail=True)
    java.write_text('class Broken { Missing x; void test(){x.call();} }')
    run('scan',tmp,'--out',idx)
    assert 'compiler.err' in run('validate','--index',idx)
print('Scanner, index, lineage and diagnostics OK')
run('trace','--field',source,'--direction','downstream','--archify','--out','.atlas/flow.dataflow.json')
export=json.loads(Path('.atlas/flow.dataflow.json').read_text(encoding='utf-8'))
assert len(export['nodes'])==len(flow['nodes'])
assert len(export['flows'])==len(flow['edges'])
run('report','--archify','--out','.atlas/project.architecture.json')
assert len(json.loads(Path('.atlas/project.architecture.json').read_text(encoding='utf-8'))['components'])==3
sys.path.insert(0,str(ROOT))
from graph import components
assert list(components(['a','b','c'],[('a','b'),('b','a'),('b','c')]))==[['a','b'],['c']]
print('Cycle detection and export OK')

# Numeric and date conversions: do not infer a value path from an unrelated field.
with tempfile.TemporaryDirectory(dir='.') as folder:
    tmp=Path(folder)
    idx=tmp/'index'
    (tmp/'Price.java').write_text("""
import java.math.BigDecimal;
import java.time.LocalDate;
class Price {
    String rate,period,date,unrelated;
    BigDecimal cost;
    LocalDate start;
    void calculate() {
        int n=switch(period) {case "Q" -> 4; default -> 1;};
        cost=new BigDecimal(rate).movePointLeft(2).multiply(BigDecimal.valueOf(n));
        start=LocalDate.parse(date);
        String noise=unrelated.trim();
    }
}
""")
    run('scan',tmp,'--out',idx)
    assert 'cost' in labels(trace('period',base=idx))
    assert 'cost' in labels(trace('rate',base=idx))
    assert 'cost' not in labels(trace('unrelated',base=idx))
    assert 'start' in labels(trace('date',base=idx))
    assert 'start' not in labels(trace('rate',base=idx))
print('Conversion rules OK')
