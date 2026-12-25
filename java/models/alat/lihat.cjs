// Foto pose model. Tiap pose: animasi@detik@putar@tunduk@naik, dipisah koma. Dipakai model.sh dan potret.py
const {chromium}=require('playwright'),fs=require('fs');const [,,geo,png,anim,out,list,cols=4,zoom=1]=process.argv;
(async()=>{const b=await chromium.launch({args:['--use-gl=swiftshader','--enable-unsafe-swiftshader']});const p=await b.newPage({viewport:{width:460*cols,height:460*Math.ceil(list.split(',').length/cols)}});
p.on('pageerror',e=>console.log('ERR',e.message));p.on('console',m=>m.type()=='error'&&console.log(m.text().slice(0,300)));
await p.route('**/*',r=>{const u=new URL(r.request().url());if(u.pathname=='/')return r.fulfill({contentType:'text/html',body:'<body style="margin:0;background:#8a93a3;display:flex;flex-wrap:wrap">'});if(u.pathname=='/v.js')return r.fulfill({path:require('path').resolve(__dirname,'../../../web/vendor/model-viewer.js'),contentType:'text/javascript'});r.abort()});
await p.goto('http://localhost/');
await p.evaluate(async({geo,png,anim,list,zoom})=>{const {StandaloneModelViewer}=await import('/v.js');let now=1e6;const real=Date.now,realP=performance.now.bind(performance);Date.now=()=>now;performance.now=()=>now;
for(const it of list.split(',')){const [clip,t=0,yaw=35,pitch=12,dy=0,dz=0]=it.split('@');const c=document.createElement('canvas');document.body.append(c);
const v=new StandaloneModelViewer(c,JSON.parse(geo)['minecraft:geometry'][0],png,{width:460,height:460,antialias:true});await v.loadedModel;v.positionCamera(1.6);const m=v.getModel();const A=JSON.parse(anim).animations;const n=Object.keys(A).find(k=>k==clip||k.endsWith('.'+clip));
const T=v.controls.target.clone();T.y+=+dy;T.z+=+dz;now=1e6;if(n){m.animator.addAnimation(n,A[n]);m.animator.play(n);now=1e6+t*1000;m.tick?m.tick():m.animator.tick()}
const y=yaw*Math.PI/180,q=pitch*Math.PI/180,D=112/zoom;v.camera.position.set(T.x+D*Math.sin(y)*Math.cos(q),T.y+D*Math.sin(q),T.z+D*Math.cos(y)*Math.cos(q));v.camera.lookAt(T);v.renderer.setClearColor(0x8a93a3,1);v.scene.background=null;
v.renderer.render(v.scene,v.camera);const im=new Image;im.src=c.toDataURL();await im.decode();c.replaceWith(im);v.renderer.dispose?.()}
},{geo:fs.readFileSync(geo,'utf8'),png:'data:image/png;base64,'+fs.readFileSync(png).toString('base64'),anim:fs.readFileSync(anim,'utf8'),list,zoom:+zoom});
await p.screenshot(out.endsWith('.png')?{path:out}:{path:out,type:'jpeg',quality:88});await b.close()})()
