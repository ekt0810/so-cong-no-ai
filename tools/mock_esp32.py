from http.server import ThreadingHTTPServer, BaseHTTPRequestHandler
from pathlib import Path
import json
class Handler(BaseHTTPRequestHandler):
    def log_message(self,*args): pass
    def do_PUT(self):
        key=self.headers.get('X-Device-Key','')
        if key not in ['demo-device-key-0001','demo-wrong-ack-0001','demo-bad-state-0001','demo-large-ack-0001']:
            self.send_response(401);self.end_headers();return
        n=int(self.headers.get('Content-Length','0'))
        if n>16000:
            self.send_response(413);self.end_headers();return
        data=json.loads(self.rfile.read(n))
        answer={'schemaVersion':1,'requestId':data['requestId'],'led':data['led'],'buzzer':data['buzzer'],'uptimeMs':12345}
        if key=='demo-wrong-ack-0001': answer['requestId']='wrong-request'
        if key=='demo-bad-state-0001': answer['led']=not answer['led']
        if key=='demo-large-ack-0001': answer['extra']='x'*6000
        with (Path(__file__).parent/'v6-lan-records.jsonl').open('a',encoding='utf-8') as f: f.write(json.dumps({'payload':data,'ack':answer},ensure_ascii=False)+'\n')
        encoded=json.dumps(answer).encode();self.send_response(200);self.send_header('Content-Type','application/json');self.send_header('Content-Length',str(len(encoded)));self.end_headers();self.wfile.write(encoded)
print('ESP32 HTTP fixture on 127.0.0.1:8766',flush=True)
ThreadingHTTPServer(('127.0.0.1',8766),Handler).serve_forever()
