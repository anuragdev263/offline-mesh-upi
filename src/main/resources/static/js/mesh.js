function meshNodePositions(devices, width=900, height=360) {
  const count = devices.length;
  if (!count) return [];
  const cx = width/2, cy = height/2;
  const rx = Math.min(width*0.36, 330), ry = Math.min(height*0.31, 112);
  return devices.map((device, index) => {
    const angle = count === 1 ? -Math.PI/2 : (-Math.PI/2 + index * (2*Math.PI/count));
    return { device, x: cx + Math.cos(angle)*rx, y: cy + Math.sin(angle)*ry };
  });
}
function renderMeshVisual(containerId, animation=null) {
  const host = $(containerId);
  if (!host) return;
  const devices = deviceCache || [];
  if (!devices.length) {
    host.innerHTML = '<div class="mesh-empty"><div class="mesh-empty-icon">⌘</div><strong>No mesh devices registered</strong><span>Register a device to populate this network view.</span></div>';
    return;
  }
  const W=900,H=360, nodes=meshNodePositions(devices,W,H);
  const byCode = new Map(nodes.map(n => [String(n.device.deviceCode),n]));
  const links=[];
  // The drawing is a visual topology aid, not a claim that physical links were detected.
  if (nodes.length > 1) {
    for (let i=0;i<nodes.length;i++) links.push([nodes[i],nodes[(i+1)%nodes.length]]);
    if (nodes.length > 3) links.push([nodes[0],nodes[Math.floor(nodes.length/2)]]);
  }
  const linkMarkup=links.map(([a,b],i)=>{
    const active=animation && String(animation.source)===String(a.device.deviceCode) && String(animation.target)===String(b.device.deviceCode);
    const reverse=animation && String(animation.source)===String(b.device.deviceCode) && String(animation.target)===String(a.device.deviceCode);
    const selected=active||reverse;
    const x1=selected&&reverse?b.x:a.x, y1=selected&&reverse?b.y:a.y;
    const x2=selected&&reverse?a.x:b.x, y2=selected&&reverse?a.y:b.y;
    const path=`M ${x1} ${y1} L ${x2} ${y2}`;
    return `<g><path d="M ${a.x} ${a.y} L ${b.x} ${b.y}" class="mesh-link ${selected?'is-active':''}"/>${selected&&animation.transferred>0?`<circle r="6" class="packet-pulse"><animateMotion dur="1.8s" repeatCount="1" fill="freeze" path="${path}"/></circle>`:''}</g>`;
  }).join('');
  const nodeMarkup=nodes.map(({device:d,x,y},i)=>{
    const online=d.online===true;
    const isSource=animation&&String(animation.source)===String(d.deviceCode);
    const isTarget=animation&&String(animation.target)===String(d.deviceCode);
    return `<g class="mesh-node ${online?'is-online':'is-offline'} ${isSource?'is-source':''} ${isTarget?'is-target':''}" transform="translate(${x} ${y})">
      <circle r="31" class="node-halo"/><circle r="23" class="node-core"/><text class="node-symbol" text-anchor="middle" y="6">${d.bridge?'⇧':'⌘'}</text>
      <rect x="-83" y="39" width="166" height="49" rx="9" class="node-label-bg"/><text class="node-name" text-anchor="middle" y="58">${escapeHtml(d.deviceName||d.deviceCode).slice(0,22)}</text><text class="node-meta" text-anchor="middle" y="75">${escapeHtml(d.deviceCode)} · ${online?'ONLINE':'OFFLINE'}</text>
      <text class="node-packets" text-anchor="middle" y="108">${Number(d.packetCount||0)} PACKET COPIES</text>
    </g>`;
  }).join('');
  const statusText=animation ? (animation.transferred>0 ? `GOSSIP SUCCESS · ${animation.transferred} COPY TRANSFERRED` : animation.duplicatesSkipped>0 ? `DUPLICATE SKIPPED · ${animation.duplicatesSkipped}` : animation.expiredSkipped>0 ? `EXPIRED · ${animation.expiredSkipped}` : 'GOSSIP COMPLETED · NO COPIES TRANSFERRED') : 'NETWORK READY · AWAITING GOSSIP';
  host.innerHTML=`<div class="mesh-canvas-wrap"><div class="mesh-canvas-status"><i class="dot ${animation&&animation.transferred>0?'online':''}"></i>${statusText}</div><svg class="mesh-svg" viewBox="0 0 ${W} ${H}" role="img" aria-label="Registered mesh device topology">${Array.from({length:9},(_,i)=>`<line x1="${i*112}" y1="0" x2="${i*112}" y2="${H}" class="mesh-grid-line"/>`).join('')}${Array.from({length:4},(_,i)=>`<line x1="0" y1="${i*100}" x2="${W}" y2="${i*100}" class="mesh-grid-line"/>`).join('')}<circle cx="450" cy="180" r="95" class="mesh-radar-ring"/><circle cx="450" cy="180" r="145" class="mesh-radar-ring outer"/>${linkMarkup}${nodeMarkup}</svg></div>`;
}
function animateGossip(source,target,result) {
  const animation={source,target,transferred:Number(result.transferred||0),duplicatesSkipped:Number(result.duplicatesSkipped||0),expiredSkipped:Number(result.expiredSkipped||0)};
  renderMeshVisual('topology',animation);
  renderMeshVisual('overviewMeshTopology',animation);
  window.setTimeout(()=>{ renderMeshVisual('topology'); renderMeshVisual('overviewMeshTopology'); },2300);
}
$('reloadNetwork').addEventListener('click', async()=>{try{await loadDevices();showToast('Topology refreshed.');}catch(e){showToast(e.message,true);}});
$('gossipForm').addEventListener('submit',async event=>{
  event.preventDefault();
  const sourceCode=$('gossipSource').value, targetCode=$('gossipTarget').value;
  if(!sourceCode||!targetCode)return showToast('Select both source and target devices.',true);
  if(sourceCode===targetCode)return showToast('Source and target must be different.',true);
  const button=event.submitter; if(button)button.disabled=true;
  try{
    // These property names match GossipController.propagate(sourceCode, targetCode).
    const result=await API.post('/api/mesh/gossip',{sourceCode,targetCode});
    animateGossip(sourceCode,targetCode,result);
    $('gossipResult').textContent=`${result.message||'Gossip operation completed.'}\nTransferred: ${result.transferred??0}\nDuplicates skipped: ${result.duplicatesSkipped??0}\nExpired skipped: ${result.expiredSkipped??0}\nStale packets skipped: ${result.stalePacketsSkipped??0}`;
    logActivity(`Gossip ${sourceCode} → ${targetCode}: ${result.transferred??0} transferred, ${result.duplicatesSkipped??0} duplicates, ${result.expiredSkipped??0} expired.`,result.transferred>0?'success':'info');
    showToast(result.transferred>0?'Packet gossip completed.': 'Gossip checked: no new packet copy transferred.');
    await loadDevices();
    animateGossip(sourceCode,targetCode,result);
  }catch(err){$('gossipResult').textContent=`Gossip failed: ${err.message}`;logActivity(`Gossip failed: ${err.message}`,'error');showToast(err.message,true);}
  finally{if(button)button.disabled=false;}
});
$('packetForm').addEventListener('submit',async event=>{
  event.preventDefault();
  const payload={senderVpa:$('packetSender').value.trim(),receiverVpa:$('packetReceiver').value.trim(),amount:Number($('packetAmount').value),encryptedPayload:$('packetPayload').value,ttl:Number($('packetTtl').value),deviceCode:$('packetDevice').value};
  if(!payload.deviceCode)return showToast('Select an originating device.',true);
  try{const result=await API.post('/api/mesh/packets',payload);$('packetResult').textContent=JSON.stringify(result,null,2);logActivity(`Mesh packet created on ${payload.deviceCode}.`,'success');showToast('Packet created.');await loadDevices();}
  catch(err){$('packetResult').textContent=`Packet creation failed: ${err.message}`;logActivity(`Packet creation failed: ${err.message}`,'error');showToast(err.message,true);}
});
