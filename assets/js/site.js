(function(){
  "use strict";
  var $=function(s,c){return (c||document).querySelector(s)};
  var $$=function(s,c){return Array.prototype.slice.call((c||document).querySelectorAll(s))};

  /* ---- theme ---- */
  var root=document.documentElement;
  try{var t=localStorage.getItem('nem-theme'); if(t)root.setAttribute('data-theme',t);}catch(e){}
  var tt=$('#theme-toggle');
  if(tt)tt.addEventListener('click',function(){
    var cur=root.getAttribute('data-theme')==='light'?'':'light';
    if(cur)root.setAttribute('data-theme',cur); else root.removeAttribute('data-theme');
    try{localStorage.setItem('nem-theme',cur);}catch(e){}
  });

  /* ---- mobile sidebar ---- */
  var sb=$('.sidebar'), scrim=$('.scrim'), mt=$('.menu-toggle');
  function closeSb(){ if(sb)sb.classList.remove('open'); if(scrim)scrim.classList.remove('open'); }
  if(mt)mt.addEventListener('click',function(){ sb.classList.toggle('open'); scrim.classList.toggle('open'); });
  if(scrim)scrim.addEventListener('click',closeSb);

  /* ---- copy buttons ---- */
  var COPY_IC='<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="9" y="9" width="11" height="11" rx="2"/><path d="M5 15V5a2 2 0 0 1 2-2h10"/></svg>';
  var OK_IC='<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"><path d="M20 6 9 17l-5-5"/></svg>';
  $$('.content pre').forEach(function(pre){
    var b=document.createElement('button'); b.className='copy'; b.type='button';
    b.setAttribute('aria-label','Copy code'); b.innerHTML=COPY_IC;
    b.addEventListener('click',function(){
      var code=pre.querySelector('code'); var txt=code?code.innerText:pre.innerText;
      navigator.clipboard.writeText(txt).then(function(){
        b.innerHTML=OK_IC; b.classList.add('ok');
        setTimeout(function(){b.innerHTML=COPY_IC; b.classList.remove('ok');},1400);
      });
    });
    pre.appendChild(b);
  });

  /* ---- wrap tables for horizontal scroll ---- */
  $$('.content table').forEach(function(tb){
    if(tb.parentNode.classList.contains('tablewrap'))return;
    var w=document.createElement('div'); w.className='tablewrap';
    tb.parentNode.insertBefore(w,tb); w.appendChild(tb);
  });

  /* ---- TOC scrollspy ---- */
  var tocLinks=$$('.toc a'); var heads=[];
  tocLinks.forEach(function(a){ var el=document.getElementById(a.getAttribute('href').slice(1)); if(el)heads.push([el,a]); });
  if(heads.length){
    var onScroll=function(){
      var y=window.scrollY+90, cur=heads[0][1];
      for(var i=0;i<heads.length;i++){ if(heads[i][0].offsetTop<=y)cur=heads[i][1]; }
      tocLinks.forEach(function(a){a.classList.toggle('active',a===cur);});
    };
    window.addEventListener('scroll',onScroll,{passive:true}); onScroll();
  }

  /* ---- lightbox ---- */
  var lb=$('#lbox'), lbImg=lb?$('img',lb):null;
  if(lb){
    $$('.shot a.frame').forEach(function(a){
      a.addEventListener('click',function(e){ e.preventDefault(); lbImg.src=a.getAttribute('href'); lb.classList.add('open'); });
    });
    lb.addEventListener('click',function(){lb.classList.remove('open');});
    document.addEventListener('keydown',function(e){ if(e.key==='Escape')lb.classList.remove('open'); });
  }

  /* ---- search (shared by the top bar and the help hub) ---- */
  var idx=null, base=(window.NEM_BASE||'');
  function load(){ if(idx)return Promise.resolve(idx);
    return fetch(base+'search-index.json').then(function(r){return r.json();}).then(function(j){idx=j;return j;}); }
  function esc(s){return s.replace(/[.*+?^${}()|[\]\\]/g,'\\$&');}

  function initSearch(box, results){
    if(!box||!results)return;
    var sel=-1;
    var wrap=box.closest('.search')||box.closest('.hub-search')||box.parentNode;
    function run(q){
      q=q.trim(); if(!q){results.classList.remove('open'); results.innerHTML=''; return;}
      var terms=q.toLowerCase().split(/\s+/).filter(Boolean);
      var hits=[];
      idx.forEach(function(p){
        var hay=(p.title+' '+p.headings.map(function(h){return h.text;}).join(' ')+' '+p.text).toLowerCase();
        var score=0, ok=true;
        terms.forEach(function(t){
          var n=hay.split(t).length-1; if(n===0)ok=false; score+=n;
          if(p.title.toLowerCase().indexOf(t)>=0)score+=40;
          p.headings.forEach(function(h){ if(h.text.toLowerCase().indexOf(t)>=0)score+=12; });
        });
        if(!ok)return;
        var anchor='', ctx=p.text.slice(0,150);
        var bestH=null;
        p.headings.forEach(function(h){ terms.forEach(function(t){ if(!bestH&&h.text.toLowerCase().indexOf(t)>=0)bestH=h; }); });
        if(bestH)anchor='#'+bestH.id;
        var li=p.text.toLowerCase().indexOf(terms[0]);
        if(li>=0)ctx=(li>40?'…':'')+p.text.slice(Math.max(0,li-40),li+120);
        hits.push({p:p,score:score,anchor:anchor,ctx:ctx,htext:bestH?bestH.text:''});
      });
      hits.sort(function(a,b){return b.score-a.score;});
      hits=hits.slice(0,8); sel=-1;
      if(!hits.length){ results.innerHTML='<div class="none">No matches for “'+q.replace(/</g,'&lt;')+'”</div>'; results.classList.add('open'); return; }
      var re=new RegExp('('+terms.map(esc).join('|')+')','ig');
      function hl(s){return s.replace(/</g,'&lt;').replace(re,'<mark>$1</mark>');}
      results.innerHTML=hits.map(function(h){
        var title=h.htext||h.p.title;
        return '<a href="'+base+h.p.url+h.anchor+'"><div class="r-page">'+hl(h.p.title)+'</div>'+
          '<div class="r-title">'+hl(title)+'</div><div class="r-ctx">'+hl(h.ctx)+'</div></a>';
      }).join('');
      results.classList.add('open');
    }
    box.addEventListener('input',function(){ load().then(function(){run(box.value);}); });
    box.addEventListener('focus',function(){ load(); if(box.value)run(box.value); });
    box.addEventListener('keydown',function(e){
      var items=$$('a',results);
      if(e.key==='ArrowDown'){e.preventDefault(); sel=Math.min(sel+1,items.length-1);}
      else if(e.key==='ArrowUp'){e.preventDefault(); sel=Math.max(sel-1,0);}
      else if(e.key==='Enter'){ if(items[sel])location.href=items[sel].getAttribute('href'); return; }
      else if(e.key==='Escape'){ box.blur(); results.classList.remove('open'); return; }
      else return;
      items.forEach(function(a,i){a.classList.toggle('sel',i===sel); if(i===sel)a.scrollIntoView({block:'nearest'});});
    });
    document.addEventListener('click',function(e){ if(!wrap.contains(e.target))results.classList.remove('open'); });
  }

  var topBox=$('#search-input');
  initSearch(topBox, $('#search-results'));
  initSearch($('#hub-search-input'), $('#hub-search-results'));
  if(topBox){
    document.addEventListener('keydown',function(e){
      if(e.key==='/'&&document.activeElement!==topBox&&!/input|textarea/i.test(document.activeElement.tagName)){ e.preventDefault(); topBox.focus(); }
    });
  }

  /* ---- reveal on scroll ---- */
  var reveals=$$('.reveal');
  if(reveals.length && 'IntersectionObserver' in window){
    var io=new IntersectionObserver(function(entries){
      entries.forEach(function(en){ if(en.isIntersecting){ en.target.classList.add('in'); io.unobserve(en.target); } });
    },{rootMargin:'0px 0px -8% 0px', threshold:0.08});
    reveals.forEach(function(el){io.observe(el);});
  } else { reveals.forEach(function(el){el.classList.add('in');}); }

  /* ---- guided install walkthrough ---- */
  (function(){
    var methods=$$('.method');
    if(!methods.length && !$('.checklist'))return;
    var store={
      get:function(k){try{return localStorage.getItem('nem-inst-'+k)==='1';}catch(e){return false;}},
      set:function(k,v){try{localStorage.setItem('nem-inst-'+k,v?'1':'0');}catch(e){}}
    };

    /* prerequisite checklist */
    $$('.check').forEach(function(lab,i){
      var cb=lab.querySelector('input'), key='pre'+i;
      if(store.get(key)){cb.checked=true; lab.classList.add('done');}
      cb.addEventListener('change',function(){ lab.classList.toggle('done',cb.checked); store.set(key,cb.checked); });
    });

    /* method chooser */
    function selectMethod(name){
      methods.forEach(function(m){m.classList.toggle('sel',m.getAttribute('data-method')===name);});
      $$('.method-panel').forEach(function(p){p.classList.toggle('show',p.getAttribute('data-panel')===name);});
      try{localStorage.setItem('nem-inst-method',name);}catch(e){}
    }
    methods.forEach(function(m){ m.addEventListener('click',function(){selectMethod(m.getAttribute('data-method'));}); });
    try{var saved=localStorage.getItem('nem-inst-method'); if(saved)selectMethod(saved);}catch(e){}

    /* steps + progress, per method panel */
    $$('.method-panel').forEach(function(panel){
      var pn=panel.getAttribute('data-panel');
      var steps=$$('.step',panel), bar=$('.bar i',panel), pc=$('.pc',panel), done=$('.install-done',panel);
      function update(){
        var n=steps.filter(function(s){return s.classList.contains('done');}).length;
        var pct=steps.length?Math.round(n/steps.length*100):0;
        if(bar)bar.style.width=pct+'%'; if(pc)pc.textContent=pct+'%';
        if(done)done.classList.toggle('show',n===steps.length&&steps.length>0);
      }
      steps.forEach(function(s,i){
        var key=pn+i, mark=$('.mark',s), sn=$('.sn',s);
        function render(){ if(mark)mark.innerHTML='<span class="dot"></span>'+(s.classList.contains('done')?'Done':'Mark done'); }
        function set(v){ s.classList.toggle('done',v); store.set(key,v); render(); update(); }
        if(store.get(key))s.classList.add('done');
        render();
        if(mark)mark.addEventListener('click',function(){ set(!s.classList.contains('done')); });
        if(sn){ sn.style.cursor='pointer'; sn.setAttribute('title','Mark done');
          sn.addEventListener('click',function(){ set(!s.classList.contains('done')); }); }
      });
      update();
    });
  })();
})();
