"""Directed graph algorithms and experimental Archify schema v1 projection."""
from collections import defaultdict
import hashlib


def components(ids, pairs):
    """Iterative Kosaraju, also works for graphs deeper than Python's call stack."""
    forward, reverse = defaultdict(list), defaultdict(list)
    for a,b in pairs:
        forward[a].append(b)
        reverse[b].append(a)
    seen, order = set(), []
    for root in ids:
        stack=[(root,False)]
        while stack:
            n,done=stack.pop()
            if done:
                order.append(n)
            elif n not in seen:
                seen.add(n)
                stack.append((n,True))
                stack.extend((v,False) for v in forward[n])
    while order:
        group,stack=[],[order.pop()]
        while stack:
            n=stack.pop()
            if n in seen:
                seen.remove(n)
                group.append(n)
                stack.extend(reverse[n])
        if group:
            yield sorted(group)


def diagnose(edges):
    for kind in ['MODULE','DEPENDS_ON','CALLS']:
        pairs=sorted({(e['a'],e['b']) for e in edges if e['kind']==kind})
        for group in components(sorted({x for p in pairs for x in p}),pairs):
            if len(group)>1:
                yield [kind,'Zyklische Gruppe · '+', '.join(group)]


def archify(g):
    flow=g['view']=='flow'
    kind={'architecture':'module','class':'class','method':'method'}.get(g['view'])
    items={n['id']:n for n in g['nodes'] if (n['kind'] not in {'field','module','method','class'} if flow else n['kind']==kind)}
    if not items or len(items)>200:
        raise ValueError('Archify-Export benötigt 1–200 Knoten. Kleinere Sicht wählen.')
    pairs=sorted({(e['a'],e['b']) for e in g['edges'] if e['a'] in items and e['b'] in items})
    groups=list(components(items,pairs))
    group={k:i for i,row in enumerate(groups) for k in row}
    levels=[0]*len(groups)
    for i,row in enumerate(groups):
        for a,b in pairs:
            if group[a]==i and group[b]!=i:
                levels[group[b]]=max(levels[group[b]],levels[i]+1)
    rows=defaultdict(int)
    ids={k:'n'+hashlib.sha256(k.encode()).hexdigest()[:16] for k in items}
    nodes=[]
    for k,n in items.items():
        col=levels[group[k]]
        row=rows[col]
        rows[col]+=1
        node=dict(id=ids[k],label=n['label'][:24],sublabel=n['kind'],
                  type={'HTTP':'frontend','DB':'database','AUDIT':'backend'}.get(n['kind'],'backend'))
        if flow:
            node.update(stage=col,row=row)
        else:
            node.update(pos=[40+col*290,50+row*130],size=[210,76])
        nodes.append(node)
    links=[{'from':ids[a],'to':ids[b],'variant':'default'} for a,b in pairs]
    meta=dict(title='CodeAtlas · '+g['view'],output='atlas.html',quality_profile='standard',
              viewBox=[max(960,300*len(rows)),max(520,180*max(rows.values())+140)])
    result=dict(schema_version=1,meta=meta,cards=[])
    if flow:
        result.update(diagram_type='dataflow',nodes=nodes,flows=links,
                      stages=[{'label':str(i+1)} for i in range(len(rows))])
    else:
        for i,link in enumerate(links):
            link['id']='edge'+str(i)
        result.update(diagram_type='architecture',components=nodes,connections=links,boundaries=[])
    return result
