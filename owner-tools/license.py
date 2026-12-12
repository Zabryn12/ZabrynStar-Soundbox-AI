"""Owner-only offline issuer. Python 3 + cryptography. Never distribute private key."""
import argparse, base64, pathlib, time, re, os
from cryptography.hazmat.primitives.asymmetric import rsa, padding
from cryptography.hazmat.primitives import serialization, hashes
p=argparse.ArgumentParser(); p.add_argument('--key', required=True, type=pathlib.Path)
s=p.add_subparsers(dest='cmd', required=True)
g=s.add_parser('init'); g.add_argument('--public', required=True, type=pathlib.Path)
i=s.add_parser('issue'); i.add_argument('--device', required=True); i.add_argument('--days', required=True, type=int); i.add_argument('--plan', choices=['BASIC','PREMIUM'], required=True)
a=p.parse_args()
if a.cmd=='init':
    key=rsa.generate_private_key(public_exponent=65537,key_size=3072)
    a.key.parent.mkdir(parents=True,exist_ok=True)
    with a.key.open('xb') as f: f.write(key.private_bytes(serialization.Encoding.PEM,serialization.PrivateFormat.PKCS8,serialization.NoEncryption()))
    a.public.parent.mkdir(parents=True,exist_ok=True)
    a.public.write_bytes(key.public_key().public_bytes(serialization.Encoding.DER,serialization.PublicFormat.SubjectPublicKeyInfo))
    print('Public key generated. Keep private key outside project, backed up securely.')
else:
    if not re.fullmatch('[0-9a-f]{64}',a.device) or not 1<=a.days<=3650: p.error('Invalid device or days')
    key=serialization.load_pem_private_key(a.key.read_bytes(),password=None)
    payload=f'ZSB2|{a.device}|{a.plan}|{int(time.time()*1000)+a.days*86400000}'.encode()
    sig=key.sign(payload,padding.PKCS1v15(),hashes.SHA256())
    enc=lambda b:base64.urlsafe_b64encode(b).decode().rstrip('=')
    print(enc(payload)+'.'+enc(sig))
