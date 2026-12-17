# Run with the original MENUX Print 2.6 Python source as first argument.
import sys,json,pathlib
s=pathlib.Path(sys.argv[1]).read_text(encoding='utf-8-sig')
exec(s[s.index('def clean('):s.index('def build_ticket(')]+s[s.index('def styled_ticket('):s.index('def driver_print(')])
for data in map(json.loads,sys.stdin):
    row=data['row']
    order=row['order']
    if 'mx_bill' in order:
        order['notes']+=' | Este pedido: R$ 15,00 | Total da mesa: R$ 79,00 | Já recebido: R$ 50,00 | SALDO A RECEBER: R$ 29,00 em 16/12/26, 21:35. Confira no painel antes de cobrar.'
        order['total']=29
    for i in row['items']:
        if i.get('item_notes'):i['options'].append(dict(name='Obs.: '+i['item_notes'],price=0))
    blocks=styled_ticket(order,row['items'])
    assert len(blocks)==len(data['blocks'])
    for x,y in zip(blocks,data['blocks']):assert x==y,(x,y)
    print(order['fulfillment'],len(blocks),'OK')
