#!/usr/bin/env python3
"""Signs a JSON file with scheme-key.pem so that the app accepts it: tools/sign.py in.json out.json"""
import base64, json, os, subprocess, sys
key = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'scheme-key.pem')
if not os.path.exists(key): sys.exit('scheme-key.pem is missing. Without it phones refuse the file.')
body = json.dumps(json.load(open(sys.argv[1], encoding='utf-8')), ensure_ascii=False, indent=1)
sig = subprocess.run(['openssl', 'dgst', '-sha256', '-sign', key], input=body.encode(), capture_output=True, check=True).stdout
open(sys.argv[2], 'w', encoding='utf-8').write('{"signature":"%s","scheme":%s}\n' % (base64.b64encode(sig).decode(), body))
