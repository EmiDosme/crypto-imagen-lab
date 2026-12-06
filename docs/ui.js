// Navegación y presentación; no modifica el motor criptográfico.
const el=id=>document.getElementById(id);
const jump=()=>el('herramienta').scrollIntoView({block:'start'});
el('start').addEventListener('click',()=>el('workTab').click());
el('startLab').addEventListener('click',()=>el('labTab').click());
for(const id of ['workTab','labTab','inspect','back'])el(id).addEventListener('click',()=>requestAnimationFrame(jump));
for(const menu of document.querySelectorAll('details.navmenu,details.exportmenu')){
 menu.addEventListener('toggle',()=>{if(menu.open)for(const other of document.querySelectorAll('details.navmenu,details.exportmenu'))if(other!==menu)other.open=false;});
 menu.addEventListener('click',e=>{if(e.target.closest('a,button')&&!e.target.closest('button:disabled'))menu.open=false;});
 document.addEventListener('click',e=>{if(!menu.contains(e.target))menu.open=false;});
 document.addEventListener('keydown',e=>{if(e.key==='Escape'&&menu.open){menu.open=false;menu.querySelector('summary').focus();}});
}
