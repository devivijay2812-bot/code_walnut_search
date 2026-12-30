const catalog = db.getSiblingDB('catalog');
const products = catalog.products;
products.deleteMany({});

const fixtures = [
  {_id:'FIX-001',name:'Alpha Drill',nameKey:'alpha drill',category:'TOOLS',priceCents:10000,active:true},
  {_id:'FIX-002',name:'Alpha Drill',nameKey:'alpha drill',category:'TOOLS',priceCents:12000,active:true},
  {_id:'FIX-003',name:'Alpha Driver',nameKey:'alpha driver',category:'TOOLS',priceCents:9000,active:true},
  {_id:'FIX-004',name:'Alpha Hidden',nameKey:'alpha hidden',category:'TOOLS',priceCents:5000,active:false},
  {_id:'FIX-005',name:'A+B Adapter',nameKey:'a+b adapter',category:'ELECTRONICS',priceCents:7000,active:true},
  {_id:'FIX-006',name:'AB Adapter',nameKey:'ab adapter',category:'ELECTRONICS',priceCents:6000,active:true},
  {_id:'FIX-007',name:'Alpha Notebook',nameKey:'alpha notebook',category:'OFFICE',priceCents:1300,active:true}
];

products.insertMany(fixtures);
const categories = ['TOOLS','OFFICE','ELECTRONICS'];
for (let start = 0; start < 50000; start += 1000) {
  const generated = [];
  for (let i = start; i < start + 1000; i++) {
    const serial = String(i).padStart(6, '0');
    const name = `Item ${serial}`;
    generated.push({
      _id: `P${serial}`,
      name,
      nameKey: name.toLowerCase(),
      category: categories[i % 3],
      priceCents: 499 + (i % 500) * 25,
      active: i % 17 !== 0
    });
  }
  products.insertMany(generated);
}

print(`Catalog documents: ${products.countDocuments({})}`);
