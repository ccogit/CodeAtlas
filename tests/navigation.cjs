// Exercise the embedded JS with a minimal DOM in environments without Chromium.
const assert=require('node:assert/strict'), fs=require('node:fs'),vm=require('node:vm');
class El {
 constructor(){this.style={};this.children=[];this.classList={toggle(){}}}
 append(e){this.children.push(e)}
 add(e){this.append(e)}
 setAttribute(k,v){this[k]=v}
 replaceChildren(){this.children=[]}
}
const el={};
const document={getElementById:id=>el[id]??=new El(),createElement:()=>new El(),createElementNS:()=>new El()};
const js=fs.readFileSync('test-output/report.html','utf8').split('<script>')[1].split('</script>')[0];
vm.runInNewContext(js+`
assert.equal(shown.length,3);
pick('api:demo.RegisterRequest#email');
$('downstream').onclick();
assert(shown.some(n=>n.kind==='DB'));
assert(shown.some(n=>n.kind==='AUDIT'));
$('path').onclick();
pick(shown.find(n=>n.kind==='DB').id);
assert(!shown.some(n=>n.kind==='AUDIT'));
assert(shown.some(n=>n.kind==='WRITE'));
$('link').onclick();
location.hash='#'+location.hash;
restore();
assert(shown.some(n=>n.kind==='DB'));
pick(target);
$('upstream').onclick();
assert(shown.some(n=>n.kind==='HTTP'));
assert(!shown.some(n=>n.kind==='AUDIT'));
`,{document,window:{},Option:El,location:{hash:''},URLSearchParams,assert,getComputedStyle:()=>({getPropertyValue:()=>''})});
console.log('Navigation OK');
