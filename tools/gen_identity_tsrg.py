#!/usr/bin/env python3
"""
26.x 的 Minecraft 已经不做混淆了（运行时就是 official 名），但 Mixin 注解处理器
仍然要求提供一份映射表，否则会报 "Unable to locate obfuscation mapping"。

这个脚本从 jar 里扫描所有类/字段/方法，生成一份 official -> official 的恒等 tsrg2 映射，
让 Mixin AP 能正常走完流程，refmap 里映射出来的也还是原名。

用法：
  python tools/gen_identity_tsrg.py <input.jar> <out.tsrg>
"""
import struct
import sys
import zipfile


def parse_class(data):
    """返回 (类名, [(字段名)], [(方法名, desc)])。"""
    pos = 8
    cp_count = struct.unpack_from('>H', data, pos)[0]
    pos += 2
    cp = [None] * cp_count
    i = 1
    while i < cp_count:
        tag = data[pos]
        pos += 1
        if tag == 1:  # Utf8
            ln = struct.unpack_from('>H', data, pos)[0]
            pos += 2
            cp[i] = data[pos:pos + ln].decode('utf-8', 'replace')
            pos += ln
        elif tag in (3, 4):  # Integer/Float
            pos += 4
        elif tag in (5, 6):  # Long/Double
            pos += 8
            i += 1
        elif tag in (7, 8, 16, 19, 20):  # Class/String/MethodType/Module/Package
            cp[i] = struct.unpack_from('>H', data, pos)[0]
            pos += 2
        elif tag in (9, 10, 11, 12, 17, 18):  # refs / NameAndType / Dynamic
            pos += 4
        elif tag == 15:  # MethodHandle
            pos += 3
        else:
            raise ValueError(f'unknown constant pool tag {tag}')
        i += 1

    access, this_class = struct.unpack_from('>HH', data, pos)
    pos += 4
    # this_class -> CONSTANT_Class -> name_index
    class_name = cp[cp[this_class]]
    pos += 2  # super_class
    ifaces = struct.unpack_from('>H', data, pos)[0]
    pos += 2 + 2 * ifaces

    def read_members(pos):
        count = struct.unpack_from('>H', data, pos)[0]
        pos += 2
        out = []
        for _ in range(count):
            _acc, name_idx, desc_idx = struct.unpack_from('>HHH', data, pos)
            pos += 6
            attrs = struct.unpack_from('>H', data, pos)[0]
            pos += 2
            for _ in range(attrs):
                _an, alen = struct.unpack_from('>HI', data, pos)
                pos += 6 + alen
            out.append((cp[name_idx], cp[desc_idx]))
        return out, pos

    fields, pos = read_members(pos)
    methods, pos = read_members(pos)
    return class_name, [f[0] for f in fields], methods


def main():
    src, out = sys.argv[1], sys.argv[2]
    lines = ['tsrg2 official srg']
    with zipfile.ZipFile(src) as z:
        for name in z.namelist():
            if not name.endswith('.class') or name.startswith('META-INF/') or name.endswith('module-info.class'):
                continue
            try:
                cls, fields, methods = parse_class(z.read(name))
            except Exception:
                continue
            lines.append(f'{cls} {cls}')
            for f in fields:
                lines.append(f'\t{f} {f}')
            for mname, desc in methods:
                lines.append(f'\t{mname} {desc} {mname}')
    with open(out, 'w', encoding='utf-8') as f:
        f.write('\n'.join(lines) + '\n')
    print(f'wrote {out}: {len(lines)} lines')


if __name__ == '__main__':
    main()
