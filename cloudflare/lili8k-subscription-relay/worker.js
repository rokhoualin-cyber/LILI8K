const SESSION_TTL_MS = 10 * 60 * 1000;
const MAX_BODY_BYTES = 16 * 1024;
const RATE_WINDOW_MS = 10 * 60 * 1000;
const RATE_LIMIT = 5;
const PHONE_JS = "(()=>{var Y=new Set([\"xtream\",\"xc\",\"xciptv\",\"xtreamcodes\",\"xtreamcode\",\"xcode\"]),G=new Set([\"stb\",\"stalker\",\"mag\",\"portal\"]),Z=new Set([\"m3u\",\"m3u8\",\"playlist\"]),A=new Set([\"get.php\",\"player_api.php\",\"panel_api.php\"]),V=/[\\u200B-\\u200F\\u202A-\\u202E\\u2060-\\u206F\\uFEFF\\u00A0]/g,ee=/(?:https?|xtream|xc|xciptv|xtreamcodes|xtreamcode|xcode|stb|stalker|mag|portal|m3u8|m3u|playlist):\\/\\/[^\\s<>\"'`]+/i,H=/^(?:(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z]{2,}|(?:\\d{1,3}\\.){3}\\d{1,3})(?::\\d{1,5})?(?:[/?#]\\S*)?$/i,te=/(?:^|[^0-9a-f])([0-9a-f]{2})([:\\-]?)([0-9a-f]{2})\\2([0-9a-f]{2})\\2([0-9a-f]{2})\\2([0-9a-f]{2})\\2([0-9a-f]{2})(?=$|[^0-9a-f])/i;function se(e){return String(e!=null?e:\"\").replace(V,\" \").replace(/\\r\\n?/g,`\n`).trim()}function y(e){return String(e!=null?e:\"\").replace(V,\"\").replace(/[\\r\\n\\t]+/g,\" \").trim()}function P(e){let s=e.replace(/\\+/g,\"%2B\");try{return decodeURIComponent(s)}catch{try{return decodeURIComponent(e)}catch{return e}}}function b(e){let s=y(e),n=s.replace(/[^0-9a-fA-F]/g,\"\").toUpperCase();return n.length===12?n.match(/.{2}/g).join(\":\"):s.replace(/-/g,\":\").toUpperCase()}function _(e){let s=y(e).replace(/&amp;/gi,\"&\");if(s=s.replace(/^[(\"'<\\[]+/,\"\").replace(/[)\"'>,.;!?]+$/,\"\"),!s)return null;let n=\"\",r=/^([a-z][a-z0-9+.-]*):\\/\\/(.*)$/i.exec(s);if(r){let x=r[1].toLowerCase(),k=r[2];if(Y.has(x))n=\"xtream\",s=\"http://\"+k;else if(G.has(x))n=\"stalker\",s=\"http://\"+k;else if(Z.has(x))n=x===\"m3u8\"?\"m3u8\":\"m3u\",s=\"http://\"+k;else if(x===\"http\"||x===\"https\")s=x+\"://\"+k;else return null}else{if(s=s.replace(/^\\/\\//,\"\"),/^[a-z][a-z0-9+.-]*:\\/\\//i.test(s)||!H.test(s))return null;s=\"http://\"+s}let t=/^(https?):\\/\\/([^/?#]*)([^?#]*)(\\?[^#]*)?(#.*)?$/i.exec(s);if(!t)return null;let l=t[1].toLowerCase(),i=t[2]||\"\",c=\"\",p=i.lastIndexOf(\"@\");if(p>=0&&(c=i.slice(0,p),i=i.slice(p+1)),!i)return null;let o=i.toLowerCase(),f=t[3]||\"\",a=new URLSearchParams((t[4]||\"\").replace(/^\\?/,\"\")),u=i.replace(/:\\d+$/,\"\").toLowerCase(),v=`${l}://${i}${f}${t[4]||\"\"}`;return a.__hint=n,{scheme:l,userinfo:c,host:i,path:f,query:a,full:v}}function re(e){return(e.query.__hint||\"\").toLowerCase()}function C(e,s){let n=new Map;e.forEach((r,t)=>{let l=t.toLowerCase();n.has(l)||n.set(l,r)});for(let r of s){let t=n.get(r);if(t!==void 0&&t.trim()!==\"\")return y(t)}return\"\"}function ne(e){return e.split(\"/\").filter(s=>s.length>0).map(P)}function E(e,s){let n=s.length?\"/\"+s.map(encodeURIComponent).join(\"/\"):\"\";return`${e.scheme}://${e.host}${n}`}function O(e,s){let n=re(e),r=ne(e.path),t=e.path.split(\"/\").filter(m=>m.length>0),l=(r[r.length-1]||\"\").toLowerCase(),i=\"/\"+r.join(\"/\"),c=e.query,p=C(c,[\"username\",\"user\",\"login\"]),o=C(c,[\"password\",\"pass\",\"pwd\"]),f=\"\",a=\"\";if(e.userinfo){let m=e.userinfo.indexOf(\":\");f=y(P(m>=0?e.userinfo.slice(0,m):e.userinfo)),a=m>=0?y(P(e.userinfo.slice(m+1))):\"\"}let h=-1;for(let m=0;m<t.length;m++){let S=r[m].toLowerCase();if(S===\"live\"||S===\"movie\"||S===\"series\"){t.length>m+2&&r[m+1]&&r[m+2]&&(h=m);break}}let u=h>=0?y(r[h+1]):\"\",g=h>=0?y(r[h+2]):\"\",v=A.has(l),x=n===\"stalker\"||/\\/stalker_portal(?:\\/|$)/i.test(i)||/\\/portal\\.php$/i.test(i)||/\\/server\\/load\\.php$/i.test(i)||/^\\/c\\/?$/i.test(e.path)&&!p&&!o&&!f;if(!x&&(f||p&&o||p&&l===\"get.php\"||o&&l===\"get.php\"||u)){let m,S=\"\",z=\"\";return f?(S=f,z=a,m=l.endsWith(\".php\")?t.slice(0,-1):t):p||o?(S=p,z=o,m=l.endsWith(\".php\")?t.slice(0,-1):t):(S=u,z=g,m=t.slice(0,h)),w(\"xtream\",E(e,m),S,z,\"\",\"\",e.host,e.full,s)}if(x){let m=e.full.split(\"#\")[0].split(\"?\")[0].replace(/\\/+$/,\"\");return w(\"stalker\",m,\"\",\"\",R(s),\"\",e.host,e.full,s)}if(n===\"xtream\"||v){let m=v?t.slice(0,-1):t,S=M(s);return w(\"xtream\",E(e,m),S.username,S.password,\"\",\"\",e.host,e.full,s)}let k=n===\"m3u8\"||/\\.m3u8$/i.test(l)?\"m3u8\":/\\.m3u$/i.test(l)||n===\"m3u\"?\"m3u\":\"\";if(k)return w(k,e.full,\"\",\"\",\"\",e.full,e.host,e.full,s);let $=C(c,[\"type\",\"output\",\"format\"]).toLowerCase(),W=/(^|_)(m3u8?|m3u_plus)($|_)/.test($)||$===\"m3u8\"||$===\"m3u\",D=l.endsWith(\".php\")&&!A.has(l),J=/\\/(?:getlist|playlist|playlists|list|lists|download|x)/i.test(i),B=new Set;c.forEach((m,S)=>B.add(S.toLowerCase()));let Q=[\"token\",\"api_key\",\"apikey\",\"key\",\"code\",\"hash\",\"auth\"].some(m=>B.has(m));if(W)return w(\"m3u\",e.full,\"\",\"\",\"\",e.full,e.host,e.full,s);let U=M(s);if(U.username&&U.password){let m=l.endsWith(\".php\")?t.slice(0,-1):t;return w(\"xtream\",E(e,m),U.username,U.password,\"\",\"\",e.host,e.full,s)}return l===\"getlist\"||D||J||Q&&(e.path.length>1||e.query.toString().length>0)&&![\"index.php\",\"\"].includes(l)?w(\"m3u\",e.full,\"\",\"\",\"\",e.full,e.host,e.full,s):w(\"unknown\",e.full,\"\",\"\",\"\",\"\",e.host,e.full,s)}function R(e){let s=/(?:mac(?:\\s*address)?|mac_address|adresse\\s*mac|sn)\\s*[:=]\\s*([0-9a-f:\\- ]{12,23})/i.exec(e);if(s){let r=b(s[1]);if(/^([0-9A-F]{2}:){5}[0-9A-F]{2}$/.test(r))return r}let n=te.exec(e);if(n){let r=b(n[0].replace(/^[^0-9a-f]/i,\"\"));if(/^([0-9A-F]{2}:){5}[0-9A-F]{2}$/.test(r))return r}return\"\"}function I(e){var l,i,c,p,o,f,a,h;let s=((i=(l=/(?:^|\\n)\\s*(?:host|hôte|server|serveur|url|link|lien|address|adresse|السيرفر|السرفر|الرابط|الخادم|العنوان)\\s*[:=]\\s*(\\S+)/i.exec(e))==null?void 0:l[1])==null?void 0:i.trim())||\"\",n=((p=(c=/(?:^|\\n)\\s*(?:username|user\\s*name|user|login|identifiant|utilisateur|المستخدم|اسم\\s*المستخدم|اليوزر|اليوزرنيم|المستعمل)\\s*[:=]\\s*(\\S+)/i.exec(e))==null?void 0:c[1])==null?void 0:p.trim())||\"\",r=((f=(o=/(?:^|\\n)\\s*(?:password|pass|pwd|mot\\s*de\\s*passe?|كلمة\\s*(?:ال)?(?:مرور|السر|السر)|الباسورد|باسورد|كلمة\\s*المرور)\\s*[:=]\\s*(\\S+)/i.exec(e))==null?void 0:o[1])==null?void 0:f.trim())||\"\",t=((h=(a=/(?:^|\\n)\\s*(?:name|nom|label|title|titre|الاسم|اسم)\\s*[:=]\\s*(.+)/i.exec(e))==null?void 0:a[1])==null?void 0:h.trim())||\"\";return{host:s,username:y(n),password:y(r),name:t}}function M(e){let s=I(e);return{username:y(s.username),password:y(s.password)}}function w(e,s,n,r,t,l,i,c,p){let o=I(p);return{type:e,name:y(o.name),server:s,username:y(n),password:y(r),mac:t||\"\",playlistUrl:l,host:ae(i),rawUrl:c}}function ae(e){return e.replace(/^[^@]*@/,\"\").replace(/:\\d+$/,\"\").toLowerCase()}function T(e,s=0){if(!e||typeof e!=\"object\"||s>2)return null;let n=new Map;for(let[u,g]of Object.entries(e))n.set(u.toLowerCase().replace(/[\\s_-]/g,\"\"),g);let r=u=>{for(let g of u){let v=n.get(g.toLowerCase().replace(/[\\s_-]/g,\"\"));if(typeof v==\"string\"&&v.trim())return y(v);if(typeof v==\"number\")return String(v)}return\"\"};for(let u of[\"subscription\",\"data\",\"payload\",\"abonnement\"]){let g=n.get(u);if(g&&typeof g==\"object\"&&!Array.isArray(g)){let v=T(g,s+1);if(v)return v}}let t=r([\"type\",\"protocol\",\"kind\",\"format\",\"sourceType\",\"source_type\"]).toLowerCase(),l=r([\"url\",\"link\",\"m3uUrl\",\"m3u_url\",\"playlistUrl\",\"playlist_url\",\"playlist\",\"m3u\",\"m3u8\"]),i=r([\"serverUrl\",\"server_url\",\"server\",\"host\",\"address\",\"portal\",\"portalUrl\",\"portal_url\",\"baseUrl\",\"base_url\",\"dns\",\"url\"]),c=r([\"username\",\"user\",\"login\",\"userName\",\"user_name\"]),p=r([\"password\",\"pass\",\"pwd\"]),o=r([\"mac\",\"macAddress\",\"mac_address\",\"macAddr\",\"mac_addr\",\"sn\"]),f=r([\"name\",\"label\",\"title\",\"nom\"]),a=null,h=l||i;if(t===\"stalker\"||t===\"mag\"||t===\"portal\"||t===\"stb\"||!t&&o&&!c){let u=i||l;u&&!/^[a-z][a-z0-9+.-]*:\\/\\//i.test(u)&&(u=\"http://\"+u),u=u.replace(/&amp;/gi,\"&\").split(\"#\")[0].split(\"?\")[0].replace(/\\/+$/,\"\"),a=w(\"stalker\",u,\"\",\"\",o?b(o):\"\",\"\",\"\",u,\"\")}else if(h){let u=F(h,!1);if(u)a={...u},t===\"xtream\"||t===\"xc\"||t===\"xciptv\"||t===\"xtreamcodes\"?(a.type=\"xtream\",i&&a.type===\"xtream\"&&(a.server=L(i))):t===\"m3u8\"?(a.type=\"m3u8\",a.server=l||a.server,a.playlistUrl=a.server):t===\"m3u\"?(a.type=\"m3u\",a.server=l||a.server,a.playlistUrl=a.server):c&&p&&a.type!==\"xtream\"&&a.type!==\"stalker\"&&(a.type=\"xtream\",a.server=L(i||a.server),a.playlistUrl=\"\");else if(i){let g=/^[a-z][a-z0-9+.-]*:\\/\\//i.test(i)?i:\"http://\"+i;c&&p?a=w(\"xtream\",L(g),c,p,\"\",\"\",\"\",g,\"\"):o&&(a=w(\"stalker\",g.replace(/\\/+$/,\"\"),\"\",\"\",b(o),\"\",\"\",g,\"\"))}}else if(i&&c&&p){let u=/^[a-z][a-z0-9+.-]*:\\/\\//i.test(i)?i:\"http://\"+i;a=w(\"xtream\",L(u),c,p,\"\",\"\",\"\",u,\"\")}else if(i&&o){let u=/^[a-z][a-z0-9+.-]*:\\/\\//i.test(i)?i:\"http://\"+i;a=w(\"stalker\",u.replace(/\\/+$/,\"\"),\"\",\"\",b(o),\"\",\"\",u,\"\")}return a?(c&&a.type===\"xtream\"&&(a.username=c),p&&a.type===\"xtream\"&&(a.password=p),o&&a.type===\"stalker\"&&/^([0-9A-F]{2}:){5}[0-9A-F]{2}$/.test(b(o))&&(a.mac=b(o)),f&&(a.name=f),a):null}function L(e){let s=y(e).replace(/&amp;/gi,\"&\"),n=/^[a-z][a-z0-9+.-]*:\\/\\//i.test(s)?s:\"http://\"+s,r=/^(https?):\\/\\/([^/?#]+)([^?#]*)/i.exec(n);if(!r)return n.replace(/\\/+$/,\"\");let t=r[3].split(\"/\").filter(Boolean);return t.length&&A.has(t[t.length-1].toLowerCase())&&t.pop(),`${r[1].toLowerCase()}://${r[2]}${t.length?\"/\"+t.join(\"/\"):\"\"}`}function N(e){let s=e.trim();if(!s.startsWith(\"{\")&&!s.startsWith(\"[\"))return null;try{let n=JSON.parse(s);if(Array.isArray(n)){for(let r of n)if(r&&typeof r==\"object\"){let t=T(r);if(t)return t}return null}if(n&&typeof n==\"object\")return T(n)}catch{return null}return null}function ie(e){let s=/^([a-z][a-z0-9+.-]*):\\/\\/[^?#]*\\?([^#]+)$/i.exec(e.trim());if(!s)return null;let n=s[1].toLowerCase();if(n===\"http\"||n===\"https\")return null;let r=new URLSearchParams(s[2]);for(let t of[\"payload\",\"data\",\"subscription\",\"sub\",\"json\"]){let l=r.get(t);if(l){let i=P(l),c=N(i);if(c)return c}}return null}function F(e,s=!0){let n=se(e);if(!n||/^#EXTM3U/i.test(n))return null;let r=N(n);if(r)return r;let t=ie(n);if(t)return t;let l=ee.exec(n.replace(/&amp;/gi,\"&\"));if(l){let o=l[0].replace(/[)\"'>,.;!?]+$/,\"\"),f=_(o);if(f){let a=O(f,n);if(a&&a.type===\"unknown\"){let h=R(n);if(h)return{...a,type:\"stalker\",mac:h,server:a.server.replace(/\\/+$/,\"\")};let u=M(n);if(u.username&&u.password)return{...a,type:\"xtream\",server:L(a.server),username:u.username,password:u.password}}return a}}let i=n.replace(/&amp;/gi,\"&\").split(/\\s+/).map(o=>o.replace(/^[(\"'<\\[]+/,\"\").replace(/[)\"'>,.;!?]+$/,\"\"));for(let o of i)if(!o.includes(\"://\")&&H.test(o)&&/[./]/.test(o)){let f=_(o);if(f)return O(f,n)}if(!s)return null;let c=I(n),p=R(n);if(c.username&&c.password){let o=\"\",f=\"\";if(c.host){let a=c.host.replace(/[)\"'>,.;!?]+$/,\"\"),h=/^[a-z][a-z0-9+.-]*:\\/\\//i.test(a)?a:\"http://\"+a,u=_(h);u&&(o=L(h),f=u.full)}return w(\"xtream\",o,c.username,c.password,\"\",\"\",\"\",f,n)}if(p){let o=\"\",f=\"\";if(c.host){let a=c.host.replace(/[)\"'>,.;!?]+$/,\"\");o=(/^[a-z][a-z0-9+.-]*:\\/\\//i.test(a)?a:\"http://\"+a).replace(/\\/+$/,\"\"),f=o}return w(\"stalker\",o,\"\",\"\",p,\"\",\"\",f,n)}return null}function K(e){return document.querySelector('[name=\"'+e+'\"]')}function d(e,s){let n=K(e);n&&(n.value=s||\"\")}function q(e){return e.name&&e.name.trim()?e.name.trim().slice(0,80):((e.host||(e.server||\"\").replace(/^https?:\\/\\//i,\"\").split(\"/\")[0]||\"\").trim()||\"Abonnement\").slice(0,80)}function j(e,s){let n=document.getElementById(\"smart-status\"),r=p=>{n&&(n.textContent=p)},t=F(e||\"\",!0);if(!t)return s&&r(\"Aucun abonnement reconnu dans ce texte. V\\xE9rifiez le lien ou les informations.\"),!1;let l=K(\"name\"),i=l?l.value.trim():\"\";if(t.type===\"xtream\")return!t.server||!t.username||!t.password?(d(\"type\",\"XTREAM\"),t.server&&d(\"server\",t.server),t.username&&d(\"username\",t.username),t.password&&d(\"password\",t.password),r(\"Informations Xtream incompl\\xE8tes : v\\xE9rifiez l\\u2019adresse, le nom d\\u2019utilisateur et le mot de passe.\"),!1):(d(\"type\",\"XTREAM\"),d(\"server\",t.server),d(\"username\",t.username),d(\"password\",t.password),d(\"mac\",\"\"),i||d(\"name\",q(t)),r(\"Abonnement Xtream d\\xE9tect\\xE9 : champs remplis. V\\xE9rifiez puis envoyez.\"),!0);if(t.type===\"stalker\")return!t.server||!t.mac?(t.server&&d(\"server\",t.server),t.mac&&d(\"mac\",t.mac),d(\"type\",\"STALKER\"),r(\"Portail Stalker d\\xE9tect\\xE9 : ajoutez l\\u2019adresse MAC indiqu\\xE9e dans votre message d\\u2019abonnement.\"),!1):(d(\"type\",\"STALKER\"),d(\"server\",t.server),d(\"mac\",t.mac),d(\"username\",\"\"),d(\"password\",\"\"),i||d(\"name\",q(t)),r(\"Portail Stalker d\\xE9tect\\xE9 : adresse et MAC remplies. V\\xE9rifiez puis envoyez.\"),!0);let c=t.playlistUrl||t.server;return(t.type===\"m3u\"||t.type===\"m3u8\")&&c?(d(\"type\",t.type===\"m3u8\"?\"M3U8\":\"M3U\"),d(\"server\",c),d(\"username\",\"\"),d(\"password\",\"\"),d(\"mac\",\"\"),i||d(\"name\",q(t)),r(t.type===\"m3u8\"?\"Playlist M3U8 d\\xE9tect\\xE9e : champ rempli. V\\xE9rifiez puis envoyez.\":\"Playlist M3U d\\xE9tect\\xE9e : champ rempli. V\\xE9rifiez puis envoyez.\"),!0):(s&&r(\"Aucun abonnement reconnu dans ce texte. V\\xE9rifiez le lien ou les informations.\"),!1)}function X(){let e=document.getElementById(\"smart-text\"),s=document.getElementById(\"smart-apply\"),n=document.getElementById(\"smart-paste\");e&&(s==null||s.addEventListener(\"click\",()=>j(e.value,!0)),n==null||n.addEventListener(\"click\",async()=>{try{let r=await navigator.clipboard.readText();if(r&&r.trim())e.value=r,j(r,!0);else{let t=document.getElementById(\"smart-status\");t&&(t.textContent=\"Le presse-papiers est vide.\")}}catch{let r=document.getElementById(\"smart-status\");r&&(r.textContent=\"Collez le texte manuellement dans la zone ci-dessus puis appuyez sur \\xAB Analyser et remplir \\xBB.\"),e.focus()}}),e.addEventListener(\"input\",()=>{let r=e.value;r.trim().length>=12&&(r.includes(\"://\")||r.includes(`\n`)||r.split(\":\").length>=6)&&j(r,!1)}))}document.readyState===\"loading\"?document.addEventListener(\"DOMContentLoaded\",X):X();})();";

function json(data, status = 200) {
  return new Response(JSON.stringify(data), { status, headers: {
    "Content-Type": "application/json; charset=utf-8",
    "Cache-Control": "no-store, no-cache, must-revalidate",
    "X-Content-Type-Options": "nosniff",
    "Referrer-Policy": "no-referrer"
  }});
}
function html(body, status = 200) {
  return new Response(body, { status, headers: {
    "Content-Type": "text/html; charset=utf-8",
    "Cache-Control": "no-store, no-cache, must-revalidate",
    "X-Content-Type-Options": "nosniff",
    "Referrer-Policy": "no-referrer",
    "Content-Security-Policy": "default-src 'none'; style-src 'unsafe-inline'; script-src 'self'; connect-src 'self'; form-action 'self'; base-uri 'none'; frame-ancestors 'none'"
  }});
}
function randomToken() {
  const bytes = new Uint8Array(32);
  crypto.getRandomValues(bytes);
  return Array.from(bytes, b => b.toString(16).padStart(2, "0")).join("");
}
async function sha256(value) {
  const digest = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(value));
  return Array.from(new Uint8Array(digest), b => b.toString(16).padStart(2, "0")).join("");
}
function safeEqual(a, b) {
  if (typeof a !== "string" || typeof b !== "string" || a.length !== b.length) return false;
  let mismatch = 0;
  for (let i = 0; i < a.length; i++) mismatch |= a.charCodeAt(i) ^ b.charCodeAt(i);
  return mismatch === 0;
}
function ensureScheme(raw) {
  const value = String(raw || "").trim().replace(/^["'<]+|["'>]+$/g, "").trim();
  return !value || value.includes("://") ? value : "http://" + value;
}
function normalizeMac(raw) {
  const compact = String(raw || "").replace(/[:\-\s]/g, "").toUpperCase();
  if (/^[0-9A-F]{12}$/.test(compact)) return compact.match(/.{2}/g).join(":");
  return String(raw || "").trim().replace(/-/g, ":").toUpperCase();
}
function normalizeSubscription(sub) {
  const type = String(sub.type || "").toUpperCase();
  let server = ensureScheme(sub.server);
  let username = String(sub.username || "").trim();
  let password = String(sub.password || "");
  let mac = String(sub.mac || "").trim();
  if (type === "XTREAM") {
    try {
      const parsed = new URL(server);
      if (!username) username = parsed.searchParams.get("username") || "";
      if (!password) password = parsed.searchParams.get("password") || "";
      let path = parsed.pathname.replace(/\/+$/, "");
      path = path.replace(/\/(player_api\.php|get\.php|panel_api\.php|xmltv\.php|enigma2\.php|c)$/i, "");
      server = parsed.origin + path;
    } catch {}
  } else if (type === "STALKER") {
    server = server.replace(/\/+$/, "");
    mac = normalizeMac(mac);
  }
  return { name: String(sub.name || "").trim(), type, server, username, password, mac: type === "STALKER" ? mac : "" };
}
function validSubscription(value) {
  if (!value || typeof value !== "object" || Array.isArray(value)) return false;
  const allowed = new Set(["name", "type", "server", "username", "password", "mac"]);
  if (Object.keys(value).some(key => !allowed.has(key))) return false;
  const name = typeof value.name === "string" ? value.name.trim() : "";
  const type = typeof value.type === "string" ? value.type.toUpperCase() : "";
  const server = typeof value.server === "string" ? value.server.trim() : "";
  const username = typeof value.username === "string" ? value.username : "";
  const password = typeof value.password === "string" ? value.password : "";
  const mac = typeof value.mac === "string" ? value.mac.trim().toUpperCase() : "";
  if (!name || name.length > 80 || server.length > 2048 || username.length > 256 ||
      password.length > 256 || mac.length > 32) return false;
  if (!["M3U", "M3U8", "XTREAM", "STALKER"].includes(type)) return false;
  let parsed;
  try { parsed = new URL(server); } catch { return false; }
  if (!["http:", "https:"].includes(parsed.protocol) || !parsed.hostname) return false;
  if (type === "XTREAM" && (!username.trim() || !password)) return false;
  if (type === "STALKER" && !/^([0-9A-F]{2}:){5}[0-9A-F]{2}$/.test(mac)) return false;
  return true;
}
function page(token) {
  return "<!doctype html><html lang=\"fr\"><meta charset=\"utf-8\"><meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">" +
    "<title>Zizo Cinéma — Ajouter un abonnement</title><body style=\"font-family:Arial,sans-serif;background:#0b070c;color:#fbf5ea;padding:22px;max-width:560px;margin:auto\">" +
    "<h2>Zizo Cinéma — Ajouter un abonnement</h2><p>Envoyez uniquement un nouvel abonnement vers votre téléviseur Zizo Cinéma. Ce lien expire après 10 minutes et ne peut être utilisé qu'une fois.</p>" +
    "<form method=\"post\" action=\"/api/submit\"><input type=\"hidden\" name=\"token\" value=\"" + token + "\">" +
    "<div class=\"smart\"><h3>Lire un abonnement (détection automatique)</h3>" +
    "<p>Collez n'importe quel lien ou message : M3U / M3U8, Xtream (get.php, player_api.php, xtream://), Stalker + adresse MAC, JSON ou QR. Les champs se remplissent automatiquement.</p>" +
    "<textarea id=\"smart-text\" rows=\"4\" placeholder=\"Ex. : http://host:8080/get.php?username=...&amp;password=... ou le message complet du fournisseur\"></textarea>" +
    "<button type=\"button\" id=\"smart-apply\">Analyser et remplir</button>" +
    "<button type=\"button\" id=\"smart-paste\" class=\"secondary\">Coller depuis le presse-papiers</button>" +
    "<p id=\"smart-status\" role=\"status\"></p></div>" +
    "<label>Nom de l'abonnement</label><input name=\"name\" maxlength=\"80\" required>" +
    "<label>Type</label><select name=\"type\"><option>M3U</option><option>M3U8</option><option>XTREAM</option><option>STALKER</option></select>" +
    "<label>URL du serveur / playlist / portail</label><input name=\"server\" maxlength=\"2048\" type=\"text\" inputmode=\"url\" autocomplete=\"url\" placeholder=\"https:// or host:port\" required>" +
    "<label>Nom d'utilisateur (Xtream)</label><input name=\"username\" maxlength=\"256\" autocomplete=\"off\">" +
    "<label>Mot de passe (Xtream)</label><input name=\"password\" maxlength=\"256\" type=\"password\" autocomplete=\"new-password\">" +
    "<label>Adresse MAC (Stalker)</label><input name=\"mac\" maxlength=\"32\" placeholder=\"00:1A:79:XX:XX:XX\">" +
    "<button type=\"submit\">Envoyer vers le téléviseur</button></form>" +
    "<style>input,select,button,textarea{box-sizing:border-box;width:100%;padding:12px;margin:7px 0 15px;border-radius:10px;border:1px solid #C49A35}button{background:#C49A35;color:#100d08;font-weight:bold}button.secondary{background:#2a2114;color:#f0e6d2;border-color:#6d5a32}label{display:block;color:#d5cdbb}textarea{font-family:ui-monospace,monospace;font-size:13px}.smart{border:1px solid #6d5a32;border-radius:12px;padding:12px;margin:14px 0 18px;background:#17130c}.smart h3{margin:0 0 6px;font-size:15px}.smart p{color:#bfb39c;font-size:13px;line-height:1.5;margin:0 0 8px}#smart-status{min-height:1.2em;color:#f0c96a}</style><script src=\"/assets/phone.js\" defer></script></body></html>";
}

export class PairingStore {
  constructor(state, env) { this.state = state; this.env = env; }

  async fetch(request) {
    const url = new URL(request.url);

    if (url.pathname === "/__rate" && request.method === "POST") {
      const now = Date.now();
      const prior = (await this.state.storage.get("rateHits")) || [];
      const recent = prior.filter(time => now - time < RATE_WINDOW_MS);
      if (recent.length >= RATE_LIMIT) return json({ error: "Rate limit exceeded" }, 429);
      recent.push(now);
      await this.state.storage.put("rateHits", recent);
      await this.state.storage.setAlarm(now + RATE_WINDOW_MS);
      return json({ ok: true });
    }

    if (url.pathname === "/__init" && request.method === "POST") {
      if (await this.state.storage.get("expiresAt")) return json({ error: "Already initialized" }, 409);
      const body = await request.json().catch(() => null);
      if (!body || typeof body.phoneToken !== "string" || typeof body.tvSecret !== "string")
        return json({ error: "Invalid initialization" }, 400);
      const expiresAt = Date.now() + SESSION_TTL_MS;
      await this.state.storage.put({
        phoneTokenHash: await sha256(body.phoneToken),
        tvSecretHash: await sha256(body.tvSecret),
        expiresAt,
        submitted: false
      });
      await this.state.storage.setAlarm(expiresAt);
      return json({ ok: true, expiresAt });
    }

    const state = Object.fromEntries(await this.state.storage.get(["phoneTokenHash", "tvSecretHash", "expiresAt", "submitted", "subscription"]));
    if (!state.expiresAt || Date.now() >= state.expiresAt) return json({ error: "Session expired" }, 410);

    if (url.pathname === "/__page-check" && request.method === "POST") {
      const body = await request.json().catch(() => null);
      const matches = body && safeEqual(await sha256(String(body.phoneToken || "")), state.phoneTokenHash);
      return matches && !state.submitted ? json({ ok: true }) : json({ error: "Invalid or used session" }, 403);
    }
    if (url.pathname === "/__submit" && request.method === "POST") {
      const body = await request.json().catch(() => null);
      if (!body || !safeEqual(await sha256(String(body.phoneToken || "")), state.phoneTokenHash))
        return json({ error: "Invalid session" }, 403);
      if (!validSubscription(body.subscription)) return json({ error: "Invalid subscription" }, 400);
      const outcome = await this.state.storage.transaction(async txn => {
        const current = Object.fromEntries(await txn.get(["phoneTokenHash", "expiresAt", "submitted"]));
        if (!current.expiresAt || Date.now() >= current.expiresAt) return "expired";
        if (!safeEqual(await sha256(String(body.phoneToken || "")), current.phoneTokenHash)) return "invalid";
        if (current.submitted) return "used";
        await txn.put({ submitted: true, subscription: body.subscription });
        return "stored";
      });
      if (outcome === "expired") return json({ error: "Session expired" }, 410);
      if (outcome === "invalid") return json({ error: "Invalid session" }, 403);
      if (outcome === "used") return json({ error: "Session already used" }, 409);
      return json({ success: true });
    }
    if (url.pathname === "/__take" && request.method === "POST") {
      const body = await request.json().catch(() => null);
      const outcome = await this.state.storage.transaction(async txn => {
        const current = Object.fromEntries(await txn.get(["tvSecretHash", "expiresAt", "submitted", "subscription"]));
        if (!current.expiresAt || Date.now() >= current.expiresAt) return { kind: "expired" };
        if (!safeEqual(await sha256(String(body.tvSecret || "")), current.tvSecretHash)) return { kind: "invalid" };
        if (!current.submitted || !current.subscription) return { kind: "pending" };
        const subscription = current.subscription;
        await txn.delete("phoneTokenHash");
        await txn.delete("tvSecretHash");
        await txn.delete("expiresAt");
        await txn.delete("submitted");
        await txn.delete("subscription");
        return { kind: "ready", subscription };
      });
      if (outcome.kind === "expired") return json({ error: "Session expired" }, 410);
      if (outcome.kind === "invalid") return json({ error: "Invalid receiver" }, 403);
      if (outcome.kind === "pending") return json({ pending: true }, 202);
      await this.state.storage.deleteAll();
      return json({ subscription: outcome.subscription });
    }
    return json({ error: "Not found" }, 404);
  }

  async alarm() { await this.state.storage.deleteAll(); }
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);

    if (url.pathname === "/assets/phone.js" && request.method === "GET") {
      return new Response(PHONE_JS, { headers: {
        "Content-Type": "application/javascript; charset=utf-8",
        "Cache-Control": "public, max-age=300",
        "X-Content-Type-Options": "nosniff"
      }});
    }

    if (url.pathname === "/health" && request.method === "GET")
      return json({ service: "Zizo Cinéma QR Relay", status: "ready" });

    if (url.pathname === "/api/sessions" && request.method === "POST") {
      const ip = request.headers.get("CF-Connecting-IP");
      if (!ip) return json({ error: "Client address unavailable" }, 400);
      const rateId = env.PAIRING.idFromName("rate:" + ip);
      const rateResult = await env.PAIRING.get(rateId).fetch("https://pairing.internal/__rate", { method: "POST" });
      if (!rateResult.ok) return json({ error: "Too many pairing sessions. Try again later." }, 429);

      const phoneToken = randomToken();
      const tvSecret = randomToken();
      const id = env.PAIRING.idFromName(phoneToken);
      const initialized = await env.PAIRING.get(id).fetch("https://pairing.internal/__init", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ phoneToken, tvSecret })
      });
      if (!initialized.ok) return json({ error: "Could not create pairing session" }, 500);
      return json({ phoneToken, tvSecret, expiresIn: SESSION_TTL_MS / 1000, url: url.origin + "/?t=" + phoneToken }, 201);
    }

    if (url.pathname === "/" && request.method === "GET") {
      const phoneToken = url.searchParams.get("t") || "";
      if (!/^[a-f0-9]{64}$/.test(phoneToken))
        return html("<h2>Zizo Cinéma QR Relay</h2><p>Ouvrez le lien QR affiché sur votre téléviseur.</p>");
      const id = env.PAIRING.idFromName(phoneToken);
      const check = await env.PAIRING.get(id).fetch("https://pairing.internal/__page-check", {
        method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ phoneToken })
      });
      if (!check.ok) return html("<h2>QR expiré ou déjà utilisé.</h2><p>Générez un nouveau QR depuis Zizo Cinéma.</p>", 410);
      return html(page(phoneToken));
    }

    if (url.pathname === "/api/submit" && request.method === "POST") {
      const declaredLength = Number(request.headers.get("Content-Length") || 0);
      if (declaredLength > MAX_BODY_BYTES) return html("<h2>Formulaire trop volumineux.</h2>", 413);
      let form;
      try {
        const rawBody = await request.arrayBuffer();
        if (rawBody.byteLength > MAX_BODY_BYTES) return html("<h2>Formulaire trop volumineux.</h2>", 413);
        form = await new Request(request.url, { method: "POST", headers: request.headers, body: rawBody }).formData();
      } catch { return html("<h2>Formulaire invalide.</h2>", 400); }
      const phoneToken = String(form.get("token") || "");
      if (!/^[a-f0-9]{64}$/.test(phoneToken)) return html("<h2>Session invalide.</h2>", 403);
      const subscription = normalizeSubscription({ name: form.get("name"), type: form.get("type"), server: form.get("server"), username: form.get("username"), password: form.get("password"), mac: form.get("mac") });
      if (!validSubscription(subscription))
        return html("<h2>Informations invalides.</h2><p>Vérifiez l'adresse, les identifiants Xtream ou l'adresse MAC Stalker, puis réessayez.</p>", 400);
      const id = env.PAIRING.idFromName(phoneToken);
      const result = await env.PAIRING.get(id).fetch("https://pairing.internal/__submit", {
        method: "POST", headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ phoneToken, subscription })
      });
      if (!result.ok)
        return html("<h2>QR expiré ou déjà utilisé.</h2><p>Générez un nouveau QR depuis Zizo Cinéma.</p>", result.status);
      return html("<h2>Abonnement envoyé à Zizo Cinéma.</h2><p>Le QR a été utilisé. Vous pouvez fermer cette page.</p>");
    }

    if (url.pathname === "/api/take" && request.method === "POST") {
      const declaredLength = Number(request.headers.get("Content-Length") || 0);
      if (declaredLength > 2048) return json({ error: "Request too large" }, 413);
      const rawBody = await request.arrayBuffer();
      if (rawBody.byteLength > 2048) return json({ error: "Request too large" }, 413);
      const body = await (async () => { try { return JSON.parse(new TextDecoder().decode(rawBody)); } catch { return null; } })();
      if (!body || !/^[a-f0-9]{64}$/.test(String(body.phoneToken || "")) ||
          !/^[a-f0-9]{64}$/.test(String(body.tvSecret || "")))
        return json({ error: "Invalid receiver request" }, 400);
      const id = env.PAIRING.idFromName(body.phoneToken);
      return env.PAIRING.get(id).fetch("https://pairing.internal/__take", {
        method: "POST", headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ tvSecret: body.tvSecret })
      });
    }
    return json({ error: "Not found" }, 404);
  }
};
