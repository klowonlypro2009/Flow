export interface Env { AI: Ai; FLOW_ACCESS_TOKEN?: string; TURNSTILE_SECRET_KEY: string; }
const ALLOWED_ORIGIN="https://flow-web-e87.pages.dev";
const cors={"Access-Control-Allow-Origin":ALLOWED_ORIGIN,"Access-Control-Allow-Methods":"POST, OPTIONS","Access-Control-Allow-Headers":"Content-Type, Authorization","Vary":"Origin","Content-Type":"application/json; charset=utf-8"};
function json(data:unknown,status=200){return new Response(JSON.stringify(data),{status,headers:cors})}
async function verifyTurnstile(token:string,request:Request,secret:string):Promise<boolean>{
 if(!secret||!token||token.length>2048)return false;
 const form=new FormData();form.set("secret",secret);form.set("response",token);const ip=request.headers.get("CF-Connecting-IP");if(ip)form.set("remoteip",ip);
 try{const response=await fetch("https://challenges.cloudflare.com/turnstile/v0/siteverify",{method:"POST",body:form});if(!response.ok)return false;const result=await response.json() as {success?:boolean;hostname?:string;action?:string;"error-codes"?:string[]};const valid=result.success===true&&result.hostname==="flow-web-e87.pages.dev"&&result.action==="flow_chat";if(!valid)console.warn("Turnstile verification rejected",{success:result.success,hostname:result.hostname,action:result.action,errorCodes:result["error-codes"]||[]});return valid}catch(error){console.warn("Turnstile verification request failed",String(error));return false}
}
export default {async fetch(request:Request,env:Env):Promise<Response>{
 const origin=request.headers.get("Origin");if(origin&&origin!==ALLOWED_ORIGIN)return json({error:"Origin not allowed."},403);
 if(request.method==="OPTIONS")return new Response(null,{status:204,headers:cors});if(request.method!=="POST")return json({error:"Use POST."},405);
 let body:{prompt?:unknown;turnstileToken?:unknown};try{body=await request.json() as typeof body}catch{return json({error:"Invalid JSON."},400)}
 if(typeof body.prompt!=="string"||!body.prompt.trim())return json({error:"A prompt is required."},400);if(body.prompt.length>6000)return json({error:"Message is too long."},413);
 const supplied=request.headers.get("Authorization")||"",native=!!env.FLOW_ACCESS_TOKEN&&supplied===`Bearer ${env.FLOW_ACCESS_TOKEN}`;
 if(!native&&(typeof body.turnstileToken!=="string"||!await verifyTurnstile(body.turnstileToken,request,env.TURNSTILE_SECRET_KEY)))return json({error:"Security verification failed. Complete the check and try again."},403);
 try{const result=await env.AI.run("@cf/meta/llama-3.1-8b-instruct",{messages:[{role:"system",content:"You are FLOW, a helpful, clear, and thoughtful AI assistant. Be accurate, concise, and explain uncertainty. Do not claim to have performed actions you have not performed."},{role:"user",content:body.prompt}],max_tokens:512,temperature:0.7}) as {response?:string};const text=result.response?.trim();if(!text)return json({error:"The cloud model returned an empty response."},502);return json({text})}
 catch{return json({error:"Cloud AI is busy or its account allowance has been reached. Try again later."},503)}
}};
