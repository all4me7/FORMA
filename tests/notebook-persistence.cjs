const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');
const html = fs.readFileSync(path.join(__dirname, '../app/src/main/assets/index.html'), 'utf8');
const notesHtml = JSON.parse(html.match(/const NOTE_HTML=("(?:\\.|[^"\\])*");/s)[1]);
const funcs = html.slice(html.indexOf('function validateNotes('), html.indexOf('function resetNotesFrame('));
const init = notesHtml.slice(notesHtml.indexOf('const notebookSnapshot='), notesHtml.indexOf('const folderColors=new Map'));
const save = html.slice(html.indexOf('function save(){'), html.indexOf('function progress('));
vm.runInNewContext(`
let disk=JSON.stringify({notebook:{notes:[['old','before','Bez folderu','inherit']],folders:[],colors:[],hidden:[],prefs:{}}});
let state=JSON.parse(disk), fail=false, writes=0;
const N={save(s){disk=s;writes++},saveDurable(s){if(fail)return false;disk=s;writes++;return true}};
${save}
${funcs}
const parent={noteData};
${init}
const store=()=>storeNotes({notes,folders,colors:[],hidden:[]});
notes.unshift(['Remont','- [ ] Farba','Bez folderu','inherit']);
assert.equal(store(),true);
assert.equal(JSON.parse(disk).notebook.notes[0][0],'Remont');
notes[0][1]='- [x] Farba'; store();
assert.equal(JSON.parse(disk).notebook.notes[0][1],'- [x] Farba');
folders.push('Remont'); store();
assert.equal(JSON.parse(disk).notebook.folders[0],'Remont');
notes[0][2]='Remont';store();
assert.equal(JSON.parse(disk).notebook.notes[0][2],'Remont');
notes.splice(1,1);store();
assert.equal(JSON.parse(disk).notebook.notes.length,1);
let before=writes;store();assert.equal(writes,before);
fail=true;notes[0][1]='new text';assert.equal(store(),false);assert.equal(JSON.parse(disk).notebook.notes[0][1],'- [x] Farba');
fail=false;assert.equal(store(),true);assert.equal(JSON.parse(disk).notebook.notes[0][1],'new text');
`, {assert});
console.log('PASS notebook persistence');
