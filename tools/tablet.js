/* Android app: scale the whole layout up on big tablets (e.g. Galaxy Tab Ultra, ~2000 CSS px wide)
   so the scoreboard fills the screen instead of sitting small in the middle. Phones stay at 1. */
(function(){
  function fit(){
    var w=innerWidth,h=innerHeight,z;
    if(w>=1000&&w>h) z=Math.min(w/1300,h/640);   // landscape: two columns, ~1240px design width
    else z=Math.min(w/720,h/1100);               // portrait: one column, 680px design width
    z=Math.max(1,Math.min(z,2));
    document.documentElement.style.setProperty('--z',z.toFixed(3));
  }
  fit();addEventListener('resize',fit);
})();
