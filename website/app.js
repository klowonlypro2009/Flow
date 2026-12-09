const form=document.querySelector("#chat-form"),input=document.querySelector("#prompt"),messages=document.querySelector("#messages"),welcome=document.querySelector("#welcome"),sendButton=document.querySelector("#send-button"),toast=document.querySelector("#toast");
let deferredInstall=null,turnstileWidget=null,turnstileToken=null,busy=false;
function notify(message){toast.textContent=message;toast.classList.add("show");setTimeout(()=>toast.classList.remove("show"),3200)}
function addMessage(text,role){welcome.hidden=true;const row=document.createElement("div");row.className="message "+role;const who=document.createElement("div");who.className="who";who.textContent=role==="user"?"Y":"✦";const bubble=document.createElement("div");bubble.className="bubble";bubble.textContent=text;row.append(who,bubble);messages.append(row);row.scrollIntoView({behavior:"smooth",block:"end"});return bubble}
function resize(){input.style.height="auto";input.style.height=Math.min(input.scrollHeight,160)+"px"}
function setBusy(value){busy=value;sendButton.disabled=value;sendButton.textContent=value?"…":"↑";input.disabled=value}
input.addEventListener("input",resize);
document.querySelectorAll(".suggestion").forEach(b=>b.addEventListener("click",()=>{input.value=b.dataset.prompt;resize();input.focus()}));
document.querySelector("#new-chat").addEventListener("click",()=>{messages.replaceChildren();welcome.hidden=false;input.value="";resize();document.querySelector("#sidebar").classList.remove("open")});
document.querySelector("#history-link").addEventListener("click",()=>notify("Chat history is coming in a future update."));
document.querySelector("#menu-button").addEventListener("click",()=>document.querySelector("#sidebar").classList.toggle("open"));
function loadTurnstile(){
 const cfg=window.FLOW_CONFIG||{},mount=document.querySelector("#turnstile-container");
 if(!cfg.turnstileSiteKey||cfg.turnstileSiteKey==="YOUR_TURNSTILE_SITE_KEY"||!mount)return;
 const render=()=>{if(!window.turnstile||turnstileWidget!==null)return;turnstileWidget=window.turnstile.render(mount,{sitekey:cfg.turnstileSiteKey,action:"flow_chat",theme:"dark",callback:t=>turnstileToken=t,"expired-callback":()=>turnstileToken=null,"error-callback":()=>{turnstileToken=null;notify("Security verification could not load. Refresh and try again.")}})};
 if(window.turnstile){render();return}
 const script=document.createElement("script");script.src="https://challenges.cloudflare.com/turnstile/v0/api.js?render=explicit";script.async=true;script.defer=true;script.onload=render;script.onerror=()=>notify("Security verification could not load.");document.head.append(script);
}
form.addEventListener("submit",async e=>{
 e.preventDefault();const text=input.value.trim();if(!text||busy)return;const cfg=window.FLOW_CONFIG||{};
 if(!cfg.workerUrl||cfg.workerUrl.includes("YOUR_WORKER")||!cfg.turnstileSiteKey||cfg.turnstileSiteKey==="YOUR_TURNSTILE_SITE_KEY"){notify("Secure cloud chat setup is not finished yet.");return}
 if(!turnstileToken){notify("Complete the Cloudflare security check first.");return}
 addMessage(text,"user");input.value="";resize();setBusy(true);const pending=addMessage("Thinking…","assistant");
 try{const response=await fetch(cfg.workerUrl.replace(/\/$/,"")+"/chat",{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({prompt:text,turnstileToken})});const data=await response.json().catch(()=>({}));if(!response.ok)throw new Error(data.verification?`${data.error||"Security verification failed."} (${data.verification})`:data.error||"FLOW could not get a response.");pending.textContent=data.text||"The cloud model returned an empty response."}
 catch(err){pending.textContent=err.message||"Connection error. Please try again.";pending.style.color="#ffb4b4"}
 finally{setBusy(false);turnstileToken=null;if(window.turnstile&&turnstileWidget!==null)window.turnstile.reset(turnstileWidget)}
});
window.addEventListener("beforeinstallprompt",e=>{e.preventDefault();deferredInstall=e;const b=document.querySelector("#install-button");b.hidden=false;b.addEventListener("click",async()=>{if(!deferredInstall)return;deferredInstall.prompt();await deferredInstall.userChoice;deferredInstall=null;b.hidden=true},{once:true})});
window.addEventListener("appinstalled",()=>notify("FLOW was added to your device."));
loadTurnstile();
if("serviceWorker" in navigator)window.addEventListener("load",()=>navigator.serviceWorker.register("/sw.js").catch(()=>{}));
