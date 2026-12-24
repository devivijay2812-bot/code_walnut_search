const catalog = db.getSiblingDB('catalog');
const products = catalog.products;
products.deleteMany({});

const fixtures = [
  {_id:'FIX-001',name:'Alpha Drill',nameKey:'alpha drill',category:'TOOLS',priceCents:10000,active:true},
  {_id:'FIX-002',name:'Alpha Drill',nameKey:'alpha drill',category:'TOOLS',priceCents:12000,active:true},
  {_id:'FIX-003',name:'Alpha Driver',nameKey:'alpha driver',category:'TOOLS',priceCents:9000,active:true},
  {_id:'FIX-004',name:'Alpha Hidden',nameKey:'alpha hidden',category:'TOOLS',priceCents:8000,active:false},
  {_id:'FIX-005',name:'A+B Adapter',nameKey:'a+b adapter',category:'ELECTRONICS',priceCents:7000,active:true},
  {_id:'FIX-006',name:'AB Adapter',nameKey:'ab adapter',category:'ELECTRONICS',priceCents:6000,active:true},
  {_id:'FIX-007',name:'Alpha Notebook',nameKey:'alpha notebook',category:'OFFICE',priceCents:5000,active:true}
];

const generated = [];
for (let i = 1; i <= 50000; i++) {
  const category = ['TOOLS','OFFICE','ELECTRONICS'][i % 3];
  generated.push({_id:`ITEM-${String(i).padStart(5,'0')}`,name:`Item ${i}`,nameKey:`item ${i}`,category,priceCents:(i % 10000) * 100,active:i % 20 !== 0});
}

products.insertMany(generated);
products.insertMany(fixtures);
