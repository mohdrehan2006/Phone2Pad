"""Small fixed QR encoder for local pairing text (QR version 4, byte mode, ECC L).
No network calls, no third-party package. Max 78 UTF-8 bytes.
"""
SIZE = 33
DATA_WORDS = 80
ECC_WORDS = 20


def gf_mul(x, y):
    z = 0
    while y:
        if y & 1:
            z ^= x
        y >>= 1
        x <<= 1
        if x & 0x100:
            x ^= 0x11D
    return z


def ecc_remainder(data):
    generator = [1]
    root = 1
    for _ in range(ECC_WORDS):
        next_poly = [0]*(len(generator)+1)
        for i, value in enumerate(generator):
            next_poly[i] ^= value
            next_poly[i+1] ^= gf_mul(value, root)
        generator = next_poly
        root = gf_mul(root, 2)
    work = list(data)+[0]*ECC_WORDS
    for i in range(len(data)):
        factor = work[i]
        for j, value in enumerate(generator):
            work[i+j] ^= gf_mul(value, factor)
    return work[-ECC_WORDS:]


def encode_data(text):
    raw = text.encode("utf-8")
    if len(raw) > 78:
        raise ValueError("Pairing text too long")
    bits = [0,1,0,0]
    def append(value,n):
        bits.extend((value>>i)&1 for i in reversed(range(n)))
    append(len(raw),8)
    for value in raw:
        append(value,8)
    bits.extend([0]*min(4, DATA_WORDS*8-len(bits)))
    bits.extend([0]*((-len(bits))%8))
    words = [sum(bits[i+j]<<(7-j) for j in range(8)) for i in range(0,len(bits),8)]
    pad = (0xEC,0x11)
    while len(words)<DATA_WORDS:
        words.append(pad[(len(words)-((len(bits)+7)//8))%2])
    return words+ecc_remainder(words)


def pairing_matrix(text):
    codewords = encode_data(text)
    modules = [[False]*SIZE for _ in range(SIZE)]
    reserved = [[False]*SIZE for _ in range(SIZE)]
    def set_fn(x,y,value):
        if 0<=x<SIZE and 0<=y<SIZE:
            modules[y][x] = bool(value)
            reserved[y][x] = True
    # Timing patterns first; finders overwrite their ends.
    for i in range(SIZE):
        set_fn(6,i,i%2==0)
        set_fn(i,6,i%2==0)
    for cx,cy in ((3,3),(SIZE-4,3),(3,SIZE-4)):
        for dy in range(-4,5):
            for dx in range(-4,5):
                dist=max(abs(dx),abs(dy))
                set_fn(cx+dx,cy+dy,dist not in (2,4))
    # Version 4 alignment pattern; remaining centers overlap finders.
    for dy in range(-2,3):
        for dx in range(-2,3):
            set_fn(26+dx,26+dy,max(abs(dx),abs(dy))!=1)
    # Format bits: ECC level L (01) and mask pattern 0.
    format_data=8
    rem=format_data
    for _ in range(10):
        rem=(rem<<1)^((rem>>9)*0x537)
    format_bits=((format_data<<10)|rem)^0x5412
    bit=lambda i:(format_bits>>i)&1
    for i in range(6): set_fn(8,i,bit(i))
    set_fn(8,7,bit(6)); set_fn(8,8,bit(7)); set_fn(7,8,bit(8))
    for i in range(9,15): set_fn(14-i,8,bit(i))
    for i in range(8): set_fn(SIZE-1-i,8,bit(i))
    for i in range(8,15): set_fn(8,SIZE-15+i,bit(i))
    set_fn(8,SIZE-8,True)
    stream=[(word>>i)&1 for word in codewords for i in reversed(range(8))]
    idx=0
    right=SIZE-1
    upward=True
    while right>=1:
        if right==6:
            right=5
        for step in range(SIZE):
            y=SIZE-1-step if upward else step
            for x in (right,right-1):
                if not reserved[y][x]:
                    value=stream[idx] if idx<len(stream) else 0
                    modules[y][x]=bool(value)^((x+y)%2==0)
                    idx+=1
        upward=not upward
        right-=2
    assert idx==807, idx
    return modules
