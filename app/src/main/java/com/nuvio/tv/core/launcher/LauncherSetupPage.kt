package com.nuvio.tv.core.launcher

/**
 * The page the TV serves to a phone on the same Wi-Fi: a short wizard. It polls the TV's status, so each step moves on
 * by itself as the user flips the switch on the TV; once debugging is on, the whole setup runs at once (Home app,
 * Home button, notifications, background) and the speed-up compile follows quietly. A phone can't run ADB, so the TV
 * runs the commands on itself (see [LocalAdbSetup]). Extra tools and the same commands for a computer sit under
 * "More options".
 */
internal object LauncherSetupPage {

    private data class Tool(val action: DeviceAction, val label: String, val note: String? = null, val confirm: String? = null)

    private val tools = listOf(
        Tool(DeviceAction.CHECK_HOME, "Which launcher is Home now?"),
        Tool(DeviceAction.ENABLE_OVERRIDE, "Turn on Home button override", "Only if Home still opens the TV's own launcher."),
        Tool(DeviceAction.ENABLE_NOTIFICATIONS, "Turn on notifications"),
        Tool(DeviceAction.KEEP_RUNNING, "Keep running in the background", "Run again if recordings stop after a restart."),
        Tool(DeviceAction.RESTORE_ORIGINAL, "Switch back to the original launcher"),
        Tool(
            DeviceAction.DISABLE_STOCK, "Turn off the TV's own launcher",
            "Only if the TV keeps going back to Google TV. If the override is ever lost, Home shows a black screen.",
            confirm = "Turn off the TV's own launcher? If the Home button override stops working, Home shows a black screen until you turn it back on here."
        ),
        Tool(
            DeviceAction.UNINSTALL_STOCK, "Remove the TV's own launcher",
            "Like turning it off, but survives a restart. Riskier.",
            confirm = "Remove the TV's own launcher for this user? If the Home button override stops working, Home shows a black screen until you turn it back on here."
        ),
        Tool(DeviceAction.ENABLE_STOCK, "Turn the TV's own launcher back on", "Use this if Home shows a black screen.")
    )

    fun html(appName: String, sections: List<SetupSection>): String {
        val toolButtons = buildString {
            tools.forEach { t ->
                append("<div class=\"tool\"><button class=\"run\" data-action=\"").append(t.action.id).append("\"")
                t.confirm?.let { append(" data-confirm=\"").append(esc(it)).append("\"") }
                append(">").append(esc(t.label)).append("</button>")
                t.note?.let { append("<span>").append(esc(it)).append("</span>") }
                append("</div>")
            }
        }
        val reference = buildString {
            sections.forEach { section ->
                append("<h4>").append(esc(section.title)).append("</h4>")
                section.warning?.let { append("<p class=\"warn\">").append(esc(it)).append("</p>") }
                section.commands.forEach { c ->
                    append("<div class=\"cmd\"><b>").append(esc(c.title)).append("</b>")
                    append("<pre>").append(esc(c.command)).append("</pre>")
                    append("<button type=\"button\" class=\"copy\" onclick=\"copyCmd(this)\">Copy</button></div>")
                }
            }
        }
        return TEMPLATE
            .replace("%%TITLE%%", esc(appName))
            .replace("%%TOOLS%%", toolButtons)
            .replace("%%REFERENCE%%", reference)
    }

    internal fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    private const val TEMPLATE = """<!doctype html><html><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1"><title>%%TITLE%% setup</title>
<style>
body{font-family:-apple-system,Roboto,sans-serif;max-width:440px;margin:0 auto;padding:24px 20px 60px;background:#111;color:#eee}
.small{font-size:13px;color:#888;margin:0 0 4px}h1{font-size:24px;margin:0 0 10px;font-weight:600}
p{color:#bbb;font-size:16px;line-height:1.45;margin:0 0 14px}.warn{color:#f0b35a;font-size:13px}
button{width:100%;box-sizing:border-box;font-size:17px;padding:14px;margin:8px 0;border-radius:10px;border:0;background:#2563eb;color:#fff;font-weight:600}
button.ghost{background:#26262b;color:#ddd;font-weight:500}button:disabled{opacity:.5}
.wait{display:flex;gap:10px;align-items:center;background:#1c1c21;border-radius:10px;padding:12px 14px;color:#aaa;font-size:15px;margin:12px 0}
.spin{width:16px;height:16px;border:2px solid #555;border-top-color:#9db7ff;border-radius:50%;animation:s 1s linear infinite;flex:none}@keyframes s{to{transform:rotate(360deg)}}
.list div{display:flex;gap:10px;align-items:center;padding:9px 0;font-size:16px;color:#777}.list .ok{color:#7ddc8f}.list .now{color:#eee}
.dot{width:16px;text-align:center;flex:none}
#code{font-size:28px;letter-spacing:10px;text-align:center;width:100%;box-sizing:border-box;padding:12px;border-radius:10px;border:1px solid #444;background:#1c1c21;color:#fff}
.err{color:#ff8a80;font-size:14px;min-height:1.2em;margin:6px 0}
.ask{background:#2a2410;border:1px solid #5a4a1a;border-radius:10px;padding:12px 14px;color:#f3d48a;font-size:15px;margin:10px 0}
details{margin-top:30px;border-top:1px solid #2a2a30;padding-top:14px}summary{font-size:15px;color:#9db7ff;cursor:pointer}
.tool{margin:6px 0}.tool button{background:#26262b;color:#ddd;font-size:15px;padding:11px;margin:4px 0;font-weight:500}.tool span{display:block;color:#888;font-size:12.5px;margin-bottom:6px}
#toolmsg{white-space:pre-wrap;font-size:14px;color:#ccc;background:#1c1c21;border-radius:8px;padding:10px;margin:8px 0;display:none}
h4{font-size:14px;margin:18px 0 6px}.cmd{background:#1b1b1f;border-radius:10px;padding:10px;margin:8px 0}.cmd b{font-size:13px}
pre{background:#0b0b0d;border-radius:8px;padding:8px;margin:6px 0;font-size:12px;white-space:pre-wrap;word-break:break-all}button.copy{width:auto;font-size:13px;padding:6px 14px;background:#fff;color:#111;margin:0}
.hide{display:none}
</style></head><body>
<div id="welcome">
<p class="small">%%TITLE%%</p><h1>Set up your TV</h1>
<p>Takes about two minutes. Afterwards Home opens Nuvio, and it starts faster.</p>
<button id="start">Start</button>
</div>
<div id="dev" class="hide">
<p class="small">Step 1 of 3</p><h1>Turn on Developer options</h1>
<p id="devPath"></p>
<div class="wait"><div class="spin"></div>Waiting for the TV</div>
</div>
<div id="debug" class="hide">
<p class="small">Step 2 of 3</p><h1 id="debugTitle"></h1>
<p id="debugPath"></p>
<div class="wait"><div class="spin"></div>Waiting for the TV</div>
</div>
<div id="pair" class="hide">
<p class="small">Step 3 of 3</p><h1>Enter the pairing code</h1>
<p id="pairHint">On the TV, under Wireless debugging, choose <b>Pair device with pairing code</b>.</p>
<input id="code" inputmode="numeric" maxlength="6" autocomplete="one-time-code" placeholder="000000">
<div class="err" id="codeErr"></div>
<button id="pairBtn">Pair</button>
</div>
<div id="work" class="hide">
<p class="small">Setting up</p><h1>Almost done</h1>
<div class="ask hide" id="allow">On your TV, tick <b>Always allow</b>, then choose <b>Allow</b>.</div>
<div class="list">
<div data-s="connect"><span class="dot"></span>Connected to the TV</div>
<div data-s="home"><span class="dot"></span>Home button</div>
<div data-s="notifications"><span class="dot"></span>Notifications</div>
<div data-s="background"><span class="dot"></span>Runs in the background</div>
</div>
</div>
<div id="done" class="hide">
<p class="small">Done</p><h1>All set</h1>
<p id="doneMsg"></p>
</div>
<div id="fail" class="hide">
<p class="small">Something went wrong</p><h1>Setup didn't finish</h1>
<p id="failMsg"></p>
<button id="retry">Try again</button>
</div>
<details id="more"><summary>More options</summary>
<div id="toolmsg"></div>
%%TOOLS%%
<details><summary>Use a computer instead</summary>%%REFERENCE%%</details>
</details>
<script>
var started=false,asked=false,toolRun=false,setupDone=false,steps=['connect','home','notifications','background'];
function el(i){return document.getElementById(i)}
function show(id){['welcome','dev','debug','pair','work','done','fail'].forEach(function(s){el(s).classList.toggle('hide',s!==id)})}
function post(url,body){return fetch(url,{method:'POST',headers:{'Content-Type':'application/x-www-form-urlencoded'},body:body||''}).then(function(r){return r.json()})}
function runSetup(code){asked=true;post('/api/setup',code?('code='+code):'').then(function(d){if(d.state==='failed'&&code){el('codeErr').textContent=d.message;asked=false}})}
function ticks(step){var i=steps.indexOf(step==='allow'?'connect':step);
 document.querySelectorAll('.list div').forEach(function(row,n){row.className=n<i?'ok':(n===i?'now':'');
  row.querySelector('.dot').textContent=n<i?'✓':(n===i?'•':'')});
 el('allow').classList.toggle('hide',step!=='allow')}
function render(d){
 if(toolRun){if(d.state==='working')return;toolRun=false;el('toolmsg').style.display='block';
  el('toolmsg').textContent=d.message||'Done.';return}
 if(d.tool){if(setupDone)return;d.state='idle'}
 if(!started){el('start').textContent=d.setUpBefore?'Run setup again':'Start';return}
 if(d.state==='working'){show('work');ticks(d.step||'connect');return}
 if(d.state==='needs_code'){show('pair');el('pairHint').innerHTML=d.pairingOpen?'Enter the code shown on the TV.':'On the TV, under Wireless debugging, choose <b>Pair device with pairing code</b>.';asked=false;return}
 if(d.state==='done'){setupDone=true;show('done');el('doneMsg').textContent=d.message||'';return}
 if(d.state==='failed'){show('fail');el('failMsg').textContent=d.message||'';return}
 if(!d.devOptions){show('dev');el('devPath').textContent=d.devPath;return}
 if(!d.debugging){show('debug');el('debugTitle').textContent='Turn on '+d.debugName;el('debugPath').textContent=d.debugPath;return}
 if(!asked){show('work');ticks('connect');runSetup()}}
function poll(){fetch('/api/status').then(function(r){return r.json()}).then(render).catch(function(){})
 .then(function(){setTimeout(poll,1000)})}
el('start').onclick=function(){started=true;el('welcome').classList.add('hide')};
el('retry').onclick=function(){asked=false;show('work');ticks('connect');runSetup()};
el('code').oninput=function(){this.value=this.value.replace(/\D/g,'').slice(0,6);el('codeErr').textContent=''};
el('pairBtn').onclick=function(){var c=el('code').value;if(c.length!==6){el('codeErr').textContent='Enter the 6-digit code.';return}
 show('work');ticks('connect');runSetup(c)};
document.querySelectorAll('button.run').forEach(function(b){b.onclick=function(){var c=b.getAttribute('data-confirm');if(c&&!confirm(c))return;
 toolRun=true;el('toolmsg').style.display='block';el('toolmsg').textContent='Working…';
 post('/api/run','action='+encodeURIComponent(b.getAttribute('data-action'))).then(function(d){if(d.state==='failed'){toolRun=false;el('toolmsg').textContent=d.message}})}});
function copyCmd(btn){var t=btn.parentNode.querySelector('pre').innerText;
var done=function(){btn.textContent='Copied';setTimeout(function(){btn.textContent='Copy'},1500)};
if(navigator.clipboard&&window.isSecureContext){navigator.clipboard.writeText(t).then(done,function(){fb(t,done)})}else{fb(t,done)}}
function fb(t,done){var a=document.createElement('textarea');a.value=t;document.body.appendChild(a);a.select();try{document.execCommand('copy');done()}catch(e){}document.body.removeChild(a)}
poll();
</script></body></html>"""
}
