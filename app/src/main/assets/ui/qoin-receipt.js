/* Public block data only. No wallet keys, network calls or mining claims. */
(function () {
  "use strict";
  const $ = id => document.getElementById(id);
  const domain = new TextEncoder().encode("QOIN/audio/v1\0");
  const tones = [174,285,396,417,528,639,741,852,963];
  const hex = bytes => Array.from(bytes, x => x.toString(16).padStart(2,"0")).join("");
  function bytes(s) {
    if (!/^[a-fA-F0-9]{64}$/.test(s)) throw Error("Enter a 64-character hexadecimal block ID or hash.");
    return Uint8Array.from(s.match(/../g), x => parseInt(x,16));
  }
  async function receipt(id, height) {
    if (!globalThis.crypto || !crypto.subtle) throw Error("Secure hashing is unavailable in this WebView.");
    if (!/^\d{1,20}$/.test(height) || BigInt(height) >= (1n<<64n)) throw Error("Invalid block height.");
    const input = new Uint8Array(domain.length+40);
    input.set(domain); new DataView(input.buffer).setBigUint64(domain.length, BigInt(height), true);
    input.set(bytes(id),domain.length+8);
    const seed = new Uint8Array(await crypto.subtle.digest("SHA-256",input));
    const data = new Uint8Array(domain.length+32+4800000);
    data.set(domain); data.set(seed,domain.length);
    const offset = domain.length+32;
    const view = new DataView(data.buffer);
    let phase=0;
    for(let second=0;second<300;second++) {
      const step=Math.floor(tones[seed[second%32]%9]*4294967296/8000);
      for(let i=0;i<8000;i++) {
        const p=phase>>>16, t=p<32768?p:65535-p;
        view.setInt16(offset+(second*8000+i)*2,Math.floor((t-16384)/8),true);
        phase=(phase+step)>>>0;
      }
      if(second%30===29) await new Promise(resolve=>setTimeout(resolve,0));
    }
    const hash=hex(new Uint8Array(await crypto.subtle.digest("SHA-256",data)));
    const wav=new ArrayBuffer(44); const w=new DataView(wav);
    for(const [pos,txt] of [[0,"RIFF"],[8,"WAVE"],[12,"fmt "],[36,"data"]]) for(let i=0;i<txt.length;i++) w.setUint8(pos+i,txt.charCodeAt(i));
    w.setUint32(4,4800036,true);w.setUint32(16,16,true);w.setUint16(20,1,true);w.setUint16(22,1,true);
    w.setUint32(24,8000,true);w.setUint32(28,16000,true);w.setUint16(32,2,true);w.setUint16(34,16,true);w.setUint32(40,4800000,true);
    return {hash, blob:new Blob([wav,data.subarray(offset)],{type:"audio/wav"})};
  }
  let url=null, generation=0;
  function clear() {
    generation++;
    const player=$("qoin-audio");player.pause();player.removeAttribute("src");player.load();
    if(url) URL.revokeObjectURL(url);url=null;
    $("qoin-result").textContent="";
  }
  for(const id of ["qoin-block","qoin-height","qoin-expected"]) $(id).addEventListener("input",clear);
  $("qoin-verify").addEventListener("click",async function(){
    clear();const current=generation;this.disabled=true;
    try {
      const expected=$("qoin-expected").value.trim().toLowerCase();
      if(expected) bytes(expected);
      const r=await receipt($("qoin-block").value.trim(),$("qoin-height").value.trim());
      if(current!==generation)return;
      if(expected && expected!==r.hash){$("qoin-result").textContent="Mismatch: "+r.hash;return;}
      $("qoin-result").textContent=(expected?"Matches supplied commitment: ":"Generated locally; not independently verified: ")+r.hash;
      url=URL.createObjectURL(r.blob);$("qoin-audio").src=url;$("qoin-audio").volume=0.15;
    }catch(e){if(current===generation)$("qoin-result").textContent=e.message;}
    finally{this.disabled=false;}
  });
  document.addEventListener("visibilitychange",()=>{if(document.hidden)clear();});
  window.addEventListener("hashchange",clear);
  window.addEventListener("pagehide",clear);
})();
