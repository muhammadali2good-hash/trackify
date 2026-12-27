"""Exercise SQL from Android sources against temporary host SQLite."""
import pathlib,re,sqlite3,tempfile
def statements(file):
    return re.findall(r'(?:execSQL|query)\("([^"]+)"',pathlib.Path('src/'+file+'.java').read_text())
schema=statements('Db')
insert=statements('Tracker')[0]
queries=statements('Main')
pin=next(s for s in queries if s.startswith('INSERT INTO pins'))
days=next(s for s in queries if s.startswith('SELECT day,'))
with tempfile.TemporaryDirectory() as tmp:
    name=tmp+'/test.db'
    db=sqlite3.connect(name)
    for sql in schema[:-1]:db.execute(sql)
    d='2026-01-01'
    for i,m in enumerate([0,111.2,111.2,0]):
        db.execute(insert,(d,i*10000,33598000+i*1000,73047000,m,int(m!=0)))
    for n in [12,3,0]:db.execute(schema[-1],(d,d,n))
    db.execute(pin,("Sam's test",33598000,73047000))
    db.commit()
    db.close()
    db=sqlite3.connect(name)
    rows=db.execute(days,('2026-01-02',)).fetchall()
    assert rows==[('2026-01-02',None,None,0),(d,222.4,15,4)],rows
    assert db.execute('SELECT name FROM pins').fetchone()==("Sam's test",)
    db.close()
    print('Host SQLite reopen, day isolation, distances, steps, pins OK')
