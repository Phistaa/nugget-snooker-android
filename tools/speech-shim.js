/* Android app: Web Speech API on top of Android's own speech recognizer (WebView has none). */
(function(){
  if(!window.AndroidSpeech)return;  // WebView may define a non-working SpeechRecognition; replace it
  var cur=null;
  function SR(){this.lang='';this.continuous=false;this.interimResults=false;
    this.onstart=null;this.onresult=null;this.onerror=null;this.onend=null;}
  SR.prototype.start=function(){cur=this;AndroidSpeech.start(this.lang||'');};
  SR.prototype.stop=function(){AndroidSpeech.stop();};
  SR.prototype.abort=function(){AndroidSpeech.stop();};
  window.__androidSR=function(type,text,isFinal){
    var r=cur;if(!r)return;
    if(type==='start'){if(r.onstart)r.onstart({});}
    else if(type==='result'){
      if(!isFinal&&!r.interimResults)return;
      var res=[{transcript:text,confidence:1}];res.isFinal=!!isFinal;
      if(r.onresult)r.onresult({resultIndex:0,results:[res]});
    }
    else if(type==='error'){if(r.onerror)r.onerror({error:text});}
    else if(type==='end'){if(r.onend)r.onend({});}
  };
  window.SpeechRecognition=window.webkitSpeechRecognition=SR;
})();
