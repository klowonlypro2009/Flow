const form=document.querySelector("#chat-form");
const input=document.querySelector("#prompt");
const messages=document.querySelector("#messages");
const welcome=document.querySelector("#welcome");
const sendButton=document.querySelector("#send-button");
const toast=document.querySelector("#toast");
let deferredInstall=null;
function notify(message){toast.textContent=message;toast.classList.add("show");setTimeout(()=>toast.classList.remove("show"),2800)}
function addMessage(text,role){welcome.hidden=true;const row=document.createElement("div");row.className="message "+role;const who=document.createElement("div");who.className="who";who.textContent=role==="user"?"Y":"✦";const bubble=document.createElement("div");bubble.className="bubble";bubble.textContent=text;row.append(who,bubble);messages.append(row);row.scrollIntoView({behavior:"smooth",block:"end"});return bubble}
function resize(){input.style.height="auto";input.style.height=Math.min(input.scrollHeight,160)+"px"}
input.addEventListener("input",resize);
document.querySelectorAll(".suggestion").forEach(button=>button.addEventListener("click",()=>{input.value=button.dataset.prompt;resize();input.focus()}));
document.querySelector("#new-chat").addEventListener("click",()=>{messages.replaceChildren();welcome.hidden=false;input.value="";resize();document.querySelector("#sidebar").classList.remove("open")});
document.querySelector("#history-link").addEventListener("click",()=>notify("Chat history will be added in a later update."));
document.querySelector("#menu-button").addEventListener("click",()=>document.querySelector("#sidebar").classList.toggle("open"));
form.addEventListener("submit",event=>{event.preventDefault();const text=input.value.trim();if(!text)return;addMessage(text,"user");input.value="";resize();const reply=addMessage("The cloud connection is being prepared. Your message is shown here, but AI replies are not enabled yet. We are securing the browser-to-Worker connection before enabling chat.","assistant");reply.style.color="#aebbd1"});
window.addEventListener("beforeinstallprompt",event=>{event.preventDefault();deferredInstall=event;const button=document.querySelector("#install-button");button.hidden=false;button.addEventListener("click",async()=>{if(!deferredInstall)return;deferredInstall.prompt();await deferredInstall.userChoice;deferredInstall=null;button.hidden=true})});
window.addEventListener("appinstalled",()=>notify("FLOW was added to your device."));
if("serviceWorker" in navigator){window.addEventListener("load",()=>navigator.serviceWorker.register("/sw.js").catch(()=>{}))}
