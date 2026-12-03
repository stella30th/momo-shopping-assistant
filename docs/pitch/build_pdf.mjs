import { chromium } from 'playwright-core';
const b = await chromium.launch({executablePath:'C:/Program Files/Google/Chrome/Application/chrome.exe'});
const p = await b.newPage({viewport:{width:1920,height:1080}});
await p.goto('file:///D:/My-Project/momo-shopping-assistant/docs/pitch/deck.html',{waitUntil:'networkidle'});
await p.evaluate(()=>document.fonts.ready);
console.log(await p.evaluate(()=>document.fonts.check('700 20px "Be Vietnam Pro"')));
await p.pdf({path:'D:/My-Project/momo-shopping-assistant/docs/pitch/Pitch_Deck_MoMo_Tro_ly_tu_do.pdf',width:'1920px',height:'1080px',printBackground:true,preferCSSPageSize:true});
await b.close();
