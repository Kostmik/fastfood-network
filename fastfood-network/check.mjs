import assert from 'node:assert/strict'
const base=process.env.BASE_URL||'http://127.0.0.1:8085/api/'
async function call(path, params, status=200){
 const r=await fetch(base+path+(params?'?'+new URLSearchParams(params):''),{method:params?'POST':'GET'})
 const body=await r.text()
 assert.equal(r.status,status,path+' '+body)
 return status===200&&body?JSON.parse(body):null
}
const state=await call('state')
const day=state.today
const report=()=>call('report?from='+day+'&to='+day)
await call('sync',{})
const before=await report()
const id=await call('orders',{})
const act=(name,args={},status)=>call('orders/'+id+'/'+name,args,status)
await act('submit',{},409)
await act('edit',{code:'burger',quantity:2})
await act('edit',{code:'cola',quantity:1})
await act('submit')
await act('start')
await act('cancel',{},409)
await act('ready',{code:'burger'})
await act('complete',{},409)
await act('ready',{code:'cola'})
await act('complete')
await act('complete',{},409)
await call('sync',{})
const expected={orders:before.orders+1,amount:before.amount+690}
assert.deepEqual(await report(),expected)
await call('sync',{replay:true})
assert.deepEqual(await report(),expected)
console.log('OK',expected)
