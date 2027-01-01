#!/usr/bin/env python3
"""
把 ProGuard mappings（official -> obf）和 MCP tsrg2（obf -> srg）合成一份
official -> srg 的 tsrg2 映射，给 Mixin 注解处理器的 -AreobfTsrgFile 用。

用法：
  python tools/gen_mixin_tsrg.py <client_mappings.txt> <joined.tsrg> <out.tsrg>
"""
import glob
import os
import re
import sys

PRIM = {
    'void': 'V', 'boolean': 'Z', 'byte': 'B', 'char': 'C', 'short': 'S',
    'int': 'I', 'long': 'J', 'float': 'F', 'double': 'D',
}


def parse_proguard(path):
    classes = {}
    members = {}
    cur = None
    with open(path, encoding='utf-8') as f:
        for raw in f:
            line = raw.rstrip('\n').rstrip('\r')
            if not line or line.startswith('#'):
                continue
            if not line.startswith(' '):
                m = re.match(r'^(\S+) -> (\S+):$', line)
                if m:
                    cur = m.group(1)
                    classes[cur] = m.group(2)
                continue
            s = line.strip()
            if ' -> ' not in s:
                continue
            left, obf = s.rsplit(' -> ', 1)
            mm = re.match(r'^(?:\d+:\d+:)?(\S+) ([^\s(]+)\(([^)]*)\)$', left)
            if mm:
                ret, name, args = mm.groups()
                members.setdefault(cur, []).append(('m', name, ret, args, obf))
            else:
                parts = left.split()
                if len(parts) == 2:
                    members.setdefault(cur, []).append(('f', parts[1], parts[0], None, obf))
    return classes, members


def parse_tsrg2(path):
    classes = {}
    methods = {}
    fields = {}
    cur = None
    with open(path, encoding='utf-8') as f:
        for raw in f:
            line = raw.rstrip('\n').rstrip('\r')
            if not line or line.startswith('tsrg2'):
                continue
            if not line.startswith('\t') and not line.startswith(' '):
                parts = line.split()
                if len(parts) >= 2:
                    cur = parts[0]
                    classes[cur] = parts[1]
                    methods.setdefault(cur, {})
                    fields.setdefault(cur, {})
                continue
            parts = line.strip().split()
            if len(parts) == 2 or len(parts) == 3:
                # field: obf srg [id]
                fields.setdefault(cur, {})[parts[0]] = parts[1]
            elif len(parts) == 4:
                # method: obf desc srg id (srg desc omitted; derive from class map)
                methods.setdefault(cur, {})[(parts[0], parts[1])] = (parts[2], None)
            elif len(parts) >= 5:
                # method: obf desc srg srgdesc [id]
                methods.setdefault(cur, {})[(parts[0], parts[1])] = (parts[2], parts[3])
    return classes, methods, fields


def official_type(t):
    if t in PRIM:
        return PRIM[t]
    if t.endswith('[]'):
        return '[' + official_type(t[:-2])
    return 'L' + t.replace('.', '/') + ';'


def obf_type(t, cls_map):
    if t in PRIM:
        return PRIM[t]
    if t.endswith('[]'):
        return '[' + obf_type(t[:-2], cls_map)
    dotted = t.replace('/', '.')
    obf = cls_map.get(dotted, cls_map.get(t, t.replace('.', '/')))
    return 'L' + obf + ';'


def remap_desc(desc, cls_map):
    def sub(m):
        return 'L' + cls_map.get(m.group(1), m.group(1)) + ';'
    return re.sub(r'L([^;]+);', sub, desc)


def build_desc(ret, args, fn):
    args = [a.strip() for a in args.split(',') if a.strip()]
    return '(' + ''.join(fn(a) for a in args) + ')' + fn(ret)


def find_mappings(cache_root, mc):
    proguard = os.path.join(cache_root, 'minecraft_tasks', mc, 'client_mappings.txt')
    tsrg_list = glob.glob(os.path.join(
        cache_root, 'mcp', 'de', 'oceanlabs', 'mcp', 'mcp_config', mc + '-*',
        'joined', 'data', 'mappings', 'joined.tsrg'))
    if not os.path.isfile(proguard):
        raise SystemExit(f'ProGuard mappings not found: {proguard}')
    if not tsrg_list:
        raise SystemExit(f'joined.tsrg not found under {cache_root} for {mc}')
    return proguard, sorted(tsrg_list)[-1]


def main():
    if len(sys.argv) == 5 and sys.argv[1] == '--mc':
        proguard, tsrg = find_mappings(sys.argv[3], sys.argv[2])
        out = sys.argv[4]
    else:
        proguard, tsrg, out = sys.argv[1], sys.argv[2], sys.argv[3]
    pg_classes, pg_members = parse_proguard(proguard)
    obf_classes, obf_methods, obf_fields = parse_tsrg2(tsrg)

    lines = ['tsrg2 official srg']
    total = 0
    for official, obf in pg_classes.items():
        srg = obf_classes.get(obf)
        if srg is None:
            continue
        lines.append(f'{official.replace(".", "/")} {srg}')
        for kind, name, a, b, obf_name in pg_members.get(official, []):
            if kind == 'f':
                srg_f = obf_fields.get(obf, {}).get(obf_name)
                if srg_f:
                    lines.append(f'\t{name} {srg_f}')
                    total += 1
            else:
                official_desc = build_desc(a, b, official_type)
                obf_desc = build_desc(a, b, lambda t: obf_type(t, pg_classes))
                hit = obf_methods.get(obf, {}).get((obf_name, obf_desc))
                if hit:
                    srg_name, srg_desc = hit
                    if srg_desc is None:
                        srg_desc = remap_desc(obf_desc, obf_classes)
                    lines.append(f'\t{name} {official_desc} {srg_name}')
                    total += 1
    with open(out, 'w', encoding='utf-8') as f:
        f.write('\n'.join(lines) + '\n')
    print(f'wrote {out}: {len(pg_classes)} classes, {total} members')


if __name__ == '__main__':
    main()
