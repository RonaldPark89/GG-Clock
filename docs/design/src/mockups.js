// Screen builders for the SyncClock mockups. Each returns an HTML string.
const ICON = {
  plus: 'M19 13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z',
  check: 'M9 16.2 4.8 12l-1.4 1.4L9 19 21 7l-1.4-1.4L9 16.2z',
  play: 'M8 5v14l11-7z',
  pause: 'M6 19h4V5H6v14zm8-14v14h4V5h-4z',
  back: 'M20 11H7.83l5.59-5.59L12 4l-8 8 8 8 1.41-1.41L7.83 13H20v-2z',
  del: 'M6 19c0 1.1.9 2 2 2h8c1.1 0 2-.9 2-2V7H6v12zM19 4h-3.5l-1-1h-5l-1 1H5v2h14V4z',
  dnd: 'M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm5 11H7v-2h10v2z',
  moon: 'M12 3a9 9 0 1 0 9 9c0-.46-.04-.92-.1-1.36a5.39 5.39 0 0 1-4.4 2.26 5.4 5.4 0 0 1-3.14-9.8C12.92 3.04 12.46 3 12 3z',
  timer: 'M15 1H9v2h6V1zm-4 13h2V8h-2v6zm8.03-6.61 1.42-1.42c-.43-.51-.9-.99-1.41-1.41l-1.42 1.42A8.96 8.96 0 0 0 12 4a9 9 0 1 0 9 9c0-2.12-.74-4.07-1.97-5.61zM12 20a7 7 0 1 1 0-14 7 7 0 0 1 0 14z',
  alarm: 'M22 5.72l-4.6-3.86-1.29 1.53 4.6 3.86L22 5.72zM7.88 3.39 6.6 1.86 2 5.71l1.29 1.53 4.59-3.85zM12.5 8H11v6l4.75 2.85.75-1.23-4-2.37V8zM12 4a9 9 0 1 0 .01 18.01A9 9 0 0 0 12 4zm0 16a7 7 0 1 1 0-14 7 7 0 0 1 0 14z',
  vib: 'M0 15h2V9H0v6zm3 2h2V7H3v10zm19-8v6h2V9h-2zm-3 8h2V7h-2v10zM16.5 3h-9C6.67 3 6 3.67 6 4.5v15c0 .83.67 1.5 1.5 1.5h9c.83 0 1.5-.67 1.5-1.5v-15c0-.83-.67-1.5-1.5-1.5zM16 19H8V5h8v14z',
  ok: 'M12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20zm-2 15-5-5 1.41-1.41L10 14.17l7.59-7.59L19 8l-9 9z',
  watch: 'M20 12c0-2.54-1.19-4.81-3.04-6.27L16 0H8l-.95 5.73A7.94 7.94 0 0 0 4 12c0 2.54 1.19 4.81 3.05 6.27L8 24h8l.96-5.73A7.976 7.976 0 0 0 20 12zM6 12a6 6 0 1 1 12 0 6 6 0 0 1-12 0z',
  snooze: 'M7.88 3.39 6.6 1.86 2 5.71l1.29 1.53 4.59-3.85zM22 5.72l-4.6-3.86-1.29 1.53 4.6 3.86L22 5.72zM12 4a9 9 0 1 0 .01 18.01A9 9 0 0 0 12 4zm0 16a7 7 0 1 1 0-14 7 7 0 0 1 0 14zm-3-9h3.63L9 15.2V17h6v-2h-3.63L15 10.8V9H9v2z',
};
const ic = (n, size = 22, color = 'currentColor') =>
  `<svg width="${size}" height="${size}" viewBox="0 0 24 24" style="display:block"><path fill="${color}" d="${ICON[n]}"/></svg>`;

let uid = 0;
// Text along the top (or bottom) of a circle of size `box`.
function curved(text, { box = 300, r = 108, color = 'var(--muted)', size = 13, bottom = false, top = 0, left = 0 } = {}) {
  const id = 'arc' + (uid++), c = box / 2;
  const d = bottom ? `M ${c - r},${c} A ${r},${r} 0 0,0 ${c + r},${c}` : `M ${c - r},${c} A ${r},${r} 0 0,1 ${c + r},${c}`;
  return `<svg class="a" style="left:${left}px;top:${top}px" width="${box}" height="${box}">
    <path id="${id}" d="${d}" fill="none"/>
    <text fill="${color}" font-size="${size}" font-weight="500" letter-spacing="0.6"><textPath href="#${id}" startOffset="50%" text-anchor="middle">${text}</textPath></text></svg>`;
}
// Progress ring starting at 12 o'clock.
function ring(pct, color, track, { box = 300, r = 145, w = 6, top = 0, left = 0 } = {}) {
  const c = box / 2, L = 2 * Math.PI * r;
  return `<svg class="a" style="left:${left}px;top:${top}px" width="${box}" height="${box}">
    <circle cx="${c}" cy="${c}" r="${r}" fill="none" stroke="${track}" stroke-width="${w}"/>
    <circle cx="${c}" cy="${c}" r="${r}" fill="none" stroke="${color}" stroke-width="${w}" stroke-linecap="round"
      stroke-dasharray="${L * pct} ${L}" transform="rotate(-90 ${c} ${c})"/></svg>`;
}
const disc = (x, y, d, bg, inner, extra = '') =>
  `<div class="c ctr" style="left:${x}px;top:${y}px;width:${d}px;height:${d}px;border-radius:50%;background:${bg};${extra}">${inner}</div>`;

/* ---------- The shared time wheel ---------- */
// cols: [{v, prev, next, label, focus}] | {ampm:'AM'}; scale 1 = watch, ~1.35 = phone
function wheel(cols, accent, dim, scale = 1) {
  const big = 38 * scale, small = 15 * scale, colW = 58 * scale;
  const parts = cols.map((col, i) => {
    if (col === ':') return `<div style="font-size:${big * .85}px;font-weight:700;color:var(--faint);margin:-${18 * scale}px ${4 * scale}px 0">:</div>`;
    if (col.ampm) {
      const seg = (t, on) => `<div style="padding:${3 * scale}px ${7 * scale}px;border-radius:${10 * scale}px;font-size:${12 * scale}px;font-weight:700;
        background:${on ? accent : 'transparent'};color:${on ? dim === 'x' ? '#000' : 'var(--onAlarm)' : 'var(--faint)'}">${t}</div>`;
      return `<div class="col" style="gap:${4 * scale}px;margin-left:${6 * scale}px;margin-top:-${16 * scale}px">${seg('AM', col.ampm === 'AM')}${seg('PM', col.ampm === 'PM')}</div>`;
    }
    const f = col.focus;
    return `<div class="col" style="width:${colW}px">
      <div style="font-size:${small}px;color:#55555f;height:${small * 1.25}px">${col.prev}</div>
      <div class="ctr" style="width:${colW}px;height:${big * 1.28}px;border-radius:${18 * scale}px;
        background:${f ? dim : 'transparent'};${f ? `box-shadow:inset 0 0 0 ${1.5 * scale}px ${accent};` : ''}
        font-size:${big}px;font-weight:700;letter-spacing:-1px;color:${f ? accent : '#fff'}">${col.v}</div>
      <div style="font-size:${small}px;color:#55555f;height:${small * 1.25}px">${col.next}</div>
      <div style="font-size:${10.5 * scale}px;color:var(--faint);margin-top:${2 * scale}px;letter-spacing:.4px">${col.label}</div>
    </div>`;
  });
  return `<div class="row" style="align-items:center">${parts.join('')}</div>`;
}
const timerWheel = (s = 1) => wheel([
  { v: '00', prev: '23', next: '01', label: 'hr' }, ':',
  { v: '05', prev: '04', next: '06', label: 'min', focus: true }, ':',
  { v: '00', prev: '59', next: '01', label: 'sec' }], 'var(--timer)', 'var(--timerDim)', s);
const alarmWheel = (s = 1) => wheel([
  { v: '07', prev: '06', next: '08', label: 'hr', focus: true }, ':',
  { v: '30', prev: '29', next: '31', label: 'min' }, { ampm: 'AM' }], 'var(--alarm)', 'var(--alarmDim)', s);

const DAYS = ['Mo', 'Tu', 'We', 'Th', 'Fr', 'Sa', 'Su'];
function dayRow(on, d = 24, gap = 4, fs = 10) {
  return `<div class="row" style="gap:${gap}px">${DAYS.map((t, i) => {
    const sel = on.includes(i + 1), wk = i >= 5;
    return `<div class="ctr" style="width:${d}px;height:${d}px;border-radius:50%;font-size:${fs}px;font-weight:${sel ? 700 : 500};
      background:${sel ? 'var(--alarm)' : 'transparent'};border:1.5px solid ${sel ? 'var(--alarm)' : 'var(--outline)'};
      color:${sel ? 'var(--onAlarm)' : wk ? 'var(--warn)' : 'var(--muted)'}">${t}</div>`;
  }).join('')}</div>`;
}
const quick = (labels, fs = 11, pad = '4px 10px') => `<div class="row" style="gap:6px">${labels.map(t =>
  `<div style="padding:${pad};border-radius:14px;border:1.5px solid var(--timerDim);background:#1a140c;color:var(--timer);font-size:${fs}px;font-weight:700;white-space:nowrap">${t}</div>`).join('')}</div>`;

/* ---------- Watch screens ---------- */
const W = (inner) => `<div class="w"><div class="clock">10:09</div>${inner}</div>`;
const dots = (n, cur, color = '#fff') => `<div class="a row" style="left:0;right:0;bottom:9px;justify-content:center;gap:5px">${
  Array.from({ length: n }, (_, i) => `<div style="width:${i === cur ? 6 : 5}px;height:${i === cur ? 6 : 5}px;border-radius:50%;background:${i === cur ? color : '#55555E'}"></div>`).join('')}</div>`;

const watch = {
  timerHome: () => W(curved('New timer') +
    ['1 min', '3 min', '5 min', '10 min'].map((t, i) => disc(i % 2 ? 204 : 96, i < 2 ? 98 : 206, 64, 'var(--timerDim)',
      `<span style="color:var(--timer);font-weight:700;font-size:15px">${t}</span>`)).join('') +
    disc(150, 152, 76, 'var(--timer)', `<div class="col" style="color:var(--onTimer)">${ic('plus', 22)}<span style="font-size:11px;font-weight:700">Custom</span></div>`) +
    dots(3, 0)),
  timerRun: () => W(ring(0.68, 'var(--timer)', 'var(--timerDim)') + curved('5 min timer') +
    `<div class="c col" style="left:150px;top:140px"><div style="font-size:62px;font-weight:700;letter-spacing:-2px">3:24</div>
     <div style="font-size:11.5px;color:var(--muted);margin-top:2px">Tap: pause · Hold: delete</div></div>` +
    `<div class="a col" style="left:14px;top:136px;gap:4px"><div style="width:6px;height:6px;border-radius:50%;background:var(--timer)"></div><div style="width:4px;height:4px;border-radius:50%;background:var(--outline);margin-left:1px"></div></div>` +
    `<div class="edge" style="background:var(--timer);color:var(--onTimer)">+1 min</div>`),
  alarmHome: () => W(ring(0.42, 'var(--alarm)', 'var(--alarmDim)') +
    `<div class="c col" style="left:150px;top:94px"><div style="font-size:12px;color:var(--muted)">Next alarm</div>
      <div class="row" style="align-items:flex-end;color:var(--alarm)"><span style="font-size:14px;margin:0 4px 9px 0">AM</span><span style="font-size:52px;font-weight:700;letter-spacing:-1.5px">7:30</span></div>
      <div style="font-size:11.5px;color:var(--muted)">in 8 hr 12 min · Mon–Fri</div></div>` +
    `<div class="a row" style="left:30px;right:30px;top:166px;height:50px;border-radius:25px;background:var(--surface);padding:0 10px 0 20px;justify-content:space-between">
      <div><div style="font-size:15px;font-weight:700">9:00 AM</div><div style="font-size:11px;color:var(--muted)">Sat, Sun · Gym</div></div>
      <div class="switch on" style="background:var(--alarmDim);color:var(--alarm);transform:scale(.8)"></div></div>` +
    `<div class="a row" style="left:44px;right:44px;top:222px;height:42px;border-radius:21px;background:var(--surface);padding:0 10px 0 18px;justify-content:space-between;opacity:.75">
      <div><div style="font-size:13px;font-weight:700;color:var(--muted)">7:00 AM</div><div style="font-size:10px;color:var(--faint)">Once</div></div>
      <div class="switch off" style="background:#2b2b33;color:#77777f;transform:scale(.7)"></div></div>` + dots(3, 1)),
  dnd: () => W(curved('Synced with phone') +
    disc(100, 146, 92, 'var(--mode)', `<div class="col" style="color:var(--onMode)">${ic('dnd', 24)}<b style="font-size:13px;margin-top:2px">DND</b><span style="font-size:11px">On</span></div>`) +
    disc(200, 146, 92, 'var(--surface)', `<div class="col" style="color:#D0D0D8">${ic('moon', 24)}<span style="font-size:13px;font-weight:600;margin-top:2px">Bedtime</span><span style="font-size:11px;color:var(--faint)">Off</span></div>`, 'box-shadow:inset 0 0 0 2px var(--outline)') +
    `<div class="a" style="left:0;right:0;top:222px;text-align:center;font-size:11px;color:var(--faint)">DND ✓ · Bedtime ✓</div>` + dots(3, 2)),
  setTimer: () => W(curved('Set timer') + `<div class="c" style="left:150px;top:128px">${timerWheel(0.92)}</div>` +
    `<div class="c" style="left:150px;top:210px">${quick(['+1 min', '+5 min', '+10 min'])}</div>` +
    `<div class="edge row" style="background:var(--timer);color:var(--onTimer);justify-content:center;gap:4px;padding-top:0;align-items:flex-start"><div class="row" style="gap:4px;margin-top:13px">${ic('play', 18)}Start</div></div>`),
  setAlarm: () => W(curved('Set alarm') + `<div class="c" style="left:150px;top:128px">${alarmWheel(0.92)}</div>` +
    `<div class="c" style="left:150px;top:212px">${dayRow([1, 2, 3, 4, 5])}</div>` +
    `<div class="edge row" style="background:var(--alarm);color:var(--onAlarm);justify-content:center;padding-top:0;align-items:flex-start"><div class="row" style="gap:4px;margin-top:13px">${ic('check', 18)}Save</div></div>`),
  ringing: () => W(`<svg class="a" width="300" height="300"><circle cx="150" cy="150" r="140" fill="none" stroke="var(--alarm)" stroke-opacity=".25" stroke-width="10"/><circle cx="150" cy="150" r="126" fill="none" stroke="var(--alarm)" stroke-opacity=".12" stroke-width="10"/></svg>` +
    `<div class="c col" style="left:150px;top:108px"><div style="font-size:12px;color:var(--muted)">Wake up</div>
      <div class="row" style="align-items:flex-end;color:var(--alarm)"><span style="font-size:14px;margin:0 4px 9px 0">AM</span><span style="font-size:52px;font-weight:700">7:30</span></div></div>` +
    disc(104, 206, 70, 'var(--surface)', `<div class="col" style="color:var(--muted)">${ic('snooze', 22)}<span style="font-size:10.5px;margin-top:2px">10 min</span></div>`, 'box-shadow:inset 0 0 0 2px var(--outline)') +
    disc(196, 206, 70, 'var(--alarm)', `<div class="col" style="color:var(--onAlarm)">${ic('check', 24)}<b style="font-size:10.5px">Dismiss</b></div>`)),
};

/* ---------- Phone screens ---------- */
function nav(active) {
  const items = [['timer', 'Timer', 'var(--timer)', 'var(--timerDim)'], ['alarm', 'Alarm', 'var(--alarm)', 'var(--alarmDim)'], ['dnd', 'DND', 'var(--mode)', 'var(--modeDim)']];
  return `<div class="nav">${items.map(([i, t, c, d], k) => `<div class="it" style="${k === active ? `color:${c};font-weight:700` : ''}">
    <div class="pill" style="background:${k === active ? d : 'transparent'}">${ic(i, 22, k === active ? c : 'var(--faint)')}</div>${t}</div>`).join('')}</div>`;
}
const P = (inner, active) => `<div class="p"><div class="status"><span>9:41</span><span style="letter-spacing:2px">▂▄▆ ◔</span></div>${inner}${active === undefined ? '' : nav(active)}</div>`;
const fab = (bg, fg, icon = 'plus') => disc(306, 624, 60, bg, ic(icon, 28, fg), 'border-radius:22px;box-shadow:0 6px 16px rgba(0,0,0,.4)');

const phone = {
  timer: () => P(`<div class="title">Timer</div>` +
    ring(0.68, 'var(--timer)', 'var(--timerDim)', { box: 250, r: 118, w: 8, top: 100, left: 55 }) +
    `<div class="c col" style="left:180px;top:212px"><div style="font-size:13px;color:var(--muted)">5 min timer</div>
      <div style="font-size:64px;font-weight:700;letter-spacing:-2px">3:24</div><div style="font-size:12px;color:var(--faint)">Ends at 9:45 AM</div></div>` +
    disc(112, 386, 52, 'var(--surface)', ic('del', 22, 'var(--muted)'), 'box-shadow:inset 0 0 0 2px var(--outline)') +
    disc(180, 386, 68, 'var(--timer)', ic('pause', 30, 'var(--onTimer)')) +
    disc(248, 386, 52, 'var(--timerDim)', `<b style="color:var(--timer);font-size:13px">+1 min</b>`) +
    `<div class="a" style="left:24px;top:438px;font-size:14px;color:var(--muted);font-weight:600">New timer</div>` +
    ['1', '3', '5', '10'].map((t, i) => disc(52 + i * 66, 496, 56, 'var(--timerDim)', `<div class="col" style="color:var(--timer);line-height:1.05"><b style="font-size:17px">${t}</b><span style="font-size:10px">min</span></div>`)).join('') +
    disc(316, 496, 56, 'var(--timer)', `<div class="col" style="color:var(--onTimer)">${ic('plus', 20)}<span style="font-size:9.5px;font-weight:700">Custom</span></div>`) +
    `<div class="card" style="top:548px;height:58px;justify-content:space-between"><div class="row" style="gap:12px"><span style="width:8px;height:8px;border-radius:50%;background:var(--timer)"></span>
      <div><div style="font-size:17px;font-weight:700">9:12</div><div style="font-size:12px;color:var(--muted)">Pasta · 10 min</div></div></div>${ic('pause', 22, 'var(--timer)')}</div>`, 0),
  alarm: () => P(`<div class="title">Alarm</div>` +
    ring(0.42, 'var(--alarm)', 'var(--alarmDim)', { box: 230, r: 108, w: 8, top: 96, left: 65 }) +
    `<div class="c col" style="left:180px;top:211px"><div style="font-size:13px;color:var(--muted)">Next alarm</div>
      <div class="row" style="align-items:flex-end;color:var(--alarm)"><span style="font-size:16px;margin:0 4px 11px 0">AM</span><span style="font-size:58px;font-weight:700;letter-spacing:-1.5px">7:30</span></div>
      <div style="font-size:12.5px;color:var(--muted)">in 8 hr 12 min · Mon–Fri</div></div>` +
    [['7:30 AM', 'Mon–Fri', true], ['9:00 AM', 'Sat, Sun · Gym', true], ['7:00 AM', 'Once', false]].map(([t, s, on], i) =>
      `<div class="card" style="top:${352 + i * 86}px;justify-content:space-between;${on ? '' : 'opacity:.6'}"><div>
        <div style="font-size:24px;font-weight:700;letter-spacing:-.5px">${t}</div><div style="font-size:13px;color:var(--muted)">${s}</div></div>
        <div class="switch ${on ? 'on' : 'off'}" style="background:${on ? 'var(--alarmDim)' : '#2b2b33'};color:${on ? 'var(--alarm)' : '#77777f'}"></div></div>`).join('') +
    fab('var(--alarm)', 'var(--onAlarm)'), 1),
  dnd: () => P(`<div class="title">Do Not Disturb</div><div class="a" style="left:24px;top:90px;font-size:14px;color:var(--muted)">Synced with Pixel Watch 5</div>` +
    disc(100, 212, 136, 'var(--mode)', `<div class="col" style="color:var(--onMode)">${ic('dnd', 34)}<b style="font-size:17px;margin-top:4px">DND</b><span style="font-size:13px">On · priority</span></div>`) +
    disc(260, 212, 136, 'var(--surface)', `<div class="col" style="color:#D0D0D8">${ic('moon', 34)}<b style="font-size:17px;margin-top:4px">Sleep mode</b><span style="font-size:13px;color:var(--faint)">Off</span></div>`, 'box-shadow:inset 0 0 0 2px var(--outline)') +
    `<div class="a" style="left:24px;right:24px;top:296px;text-align:center;font-size:12.5px;color:var(--faint)">Phone sleep mode ↔ watch bedtime mode</div>` +
    `<div class="a" style="left:16px;right:16px;top:336px;border-radius:28px;background:var(--surface);padding:8px 20px">${
      [['Notification access', 'Allowed'], ['Display over other apps', 'Allowed'], ['Battery', 'Unrestricted'], ['Watch', 'Connected']].map(([a, b], i) =>
        `<div class="row" style="justify-content:space-between;height:48px;${i ? 'border-top:1px solid #2a2a31' : ''}"><span style="font-size:15px">${a}</span>
         <span class="row" style="gap:6px;font-size:13px;color:var(--muted)">${b}${ic('ok', 18, 'var(--mode)')}</span></div>`).join('')}</div>` +
    `<div class="a ctr" style="left:70px;right:70px;top:566px;height:46px;border-radius:23px;box-shadow:inset 0 0 0 1.5px var(--mode);color:var(--mode);font-weight:600;font-size:15px;gap:8px">${ic('watch', 18, 'var(--mode)')}Send to watch now</div>`, 2),
  setTimer: () => P(`<div class="topbar">${ic('back', 24)}Set timer</div>` +
    ring(1, 'var(--timer)', 'var(--timerDim)', { box: 300, r: 140, w: 4, top: 104, left: 30 }) +
    `<div class="c" style="left:180px;top:250px">${timerWheel(1.3)}</div>` +
    `<div class="a" style="left:0;right:0;top:420px;text-align:center;font-size:12.5px;color:var(--faint)">Tap a column, then swipe up or down</div>` +
    `<div class="c" style="left:180px;top:476px">${quick(['+1 min', '+5 min', '+10 min'], 14, '7px 14px')}</div>` +
    disc(180, 640, 84, 'var(--timer)', `<div class="col" style="color:var(--onTimer)">${ic('play', 30)}<b style="font-size:13px">Start</b></div>`)),
  setAlarm: () => P(`<div class="topbar">${ic('back', 24)}Set alarm</div>` +
    ring(1, 'var(--alarm)', 'var(--alarmDim)', { box: 300, r: 140, w: 4, top: 104, left: 30 }) +
    `<div class="c" style="left:180px;top:250px">${alarmWheel(1.3)}</div>` +
    `<div class="a" style="left:0;right:0;top:420px;text-align:center;font-size:12.5px;color:var(--faint)">Tap a column, then swipe up or down</div>` +
    `<div class="c" style="left:180px;top:476px">${dayRow([1, 2, 3, 4, 5], 38, 7, 13)}</div>` +
    `<div class="a row" style="left:24px;right:24px;top:516px;justify-content:space-between;color:var(--muted);font-size:14px">
      <span class="row" style="gap:8px">${ic('vib', 20)}Vibrate</span><div class="switch on" style="background:var(--alarmDim);color:var(--alarm)"></div></div>` +
    disc(180, 640, 84, 'var(--alarm)', `<div class="col" style="color:var(--onAlarm)">${ic('check', 32)}<b style="font-size:13px">Save</b></div>`)),
  ringing: () => P(`<svg class="a" style="left:0;top:110px" width="360" height="360"><circle cx="180" cy="180" r="170" fill="none" stroke="var(--alarm)" stroke-opacity=".12" stroke-width="14"/><circle cx="180" cy="180" r="146" fill="none" stroke="var(--alarm)" stroke-opacity=".22" stroke-width="14"/><circle cx="180" cy="180" r="122" fill="var(--alarmDim)"/></svg>` +
    `<div class="c col" style="left:180px;top:290px"><div style="font-size:15px;color:var(--muted)">Wake up</div>
      <div class="row" style="align-items:flex-end;color:var(--alarm)"><span style="font-size:18px;margin:0 5px 13px 0">AM</span><span style="font-size:72px;font-weight:700;letter-spacing:-2px">7:30</span></div>
      <div style="font-size:13px;color:var(--faint)">Ringing on your watch too</div></div>` +
    disc(110, 600, 96, 'var(--surface)', `<div class="col" style="color:var(--muted)">${ic('snooze', 30)}<span style="font-size:13px;margin-top:2px">Snooze</span></div>`, 'box-shadow:inset 0 0 0 2px var(--outline)') +
    disc(250, 600, 96, 'var(--alarm)', `<div class="col" style="color:var(--onAlarm)">${ic('check', 34)}<b style="font-size:13px">Dismiss</b></div>`)),
};

function render(target, items, cols) {
  document.querySelector(target).style.gridTemplateColumns = `repeat(${cols}, auto)`;
  document.querySelector(target).innerHTML = items.map(([html, t, s]) =>
    `<div class="cell">${html}<div class="cap"><b>${t}</b><span>${s}</span></div></div>`).join('');
}
