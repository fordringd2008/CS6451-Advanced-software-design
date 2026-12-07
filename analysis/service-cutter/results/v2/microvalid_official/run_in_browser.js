// Sends each candidate in input_candidates.json to the official MicroValid program
// (POST /evaluateSystem, http://localhost:8040) and collects the four test scores.
// How we ran it (4 Dec 2026): open http://localhost:8040 in a browser, set
//   window.__P = <contents of input_candidates.json>
// in the developer console, then paste this script. The result is in window.MVOUT.
// Note: MicroValid splits the system name on "_", so the name must contain "_" ("hotel_cand<i>").
const P=window.__P;const dirs={O:'OUTGOING',I:'INCOMING',B:'BIDIRECTIONAL'};
const out=[];
for (const c of P.C){
  const names=c.name.split(' | ').map((_,i)=>'Service '+String.fromCharCode(65+i));
  const services=c.svc.map((s,i)=>({id:String.fromCharCode(65+i),name:names[i],nanoentities:s.map(k=>P.NE[k])}));
  const relations=c.rel.map(([a,b,d,sh])=>({serviceA:names[a],serviceB:names[b],direction:dirs[d],sharedEntities:sh.map(k=>P.NE[k])}));
  const ucr={}; c.resp.forEach((si,ui)=>{ if(si===null) return; (ucr[names[si]]=ucr[names[si]]||[]).push(P.UCS[ui]); });
  const body={name:'hotel_cand'+out.length,services,relations,useCaseResponsibility:ucr,averageType:'MEAN',similaritiesAlgorithms:[],repo:null};
  const r=await fetch('/evaluateSystem',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify(body)}).then(r=>r.json());
  if(r.errorMessage){out.push([c.name,'ERR '+r.errorMessage]);continue;}
  const flat={}; for(const grp of Object.values(r.results)) for(const [k,v] of Object.entries(grp)) flat[k]=v.score;
  out.push([c.name,flat.DEPENDENCIES_COMPOSITION_TEST,flat.NANOENTITIES_COMPOSITION_TEST,flat.ENTITIES_COMPOSITION_TEST,flat.RESPONSIBILITIES_COMPOSITION_TEST]);
}
window.MVOUT=out; JSON.stringify(out)