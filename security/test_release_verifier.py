import hashlib
import os
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

VERIFIER = Path(__file__).with_name('verify_release.py')

class ReleaseVerifierTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.work = tempfile.TemporaryDirectory()
        cls.root = Path(cls.work.name)
        cls.private = cls.root/'private.pem'
        cls.key = cls.root/'public.pem'
        cls.jar = cls.root/'conductor-server-3.34.10.jar'
        cls.manifest = cls.root/'release.sha256'
        cls.signature = cls.root/'release.sig'
        cls.run_openssl('genpkey','-algorithm','RSA','-pkeyopt','rsa_keygen_bits:2048','-out',cls.private)
        cls.run_openssl('pkey','-in',cls.private,'-pubout','-out',cls.key)
        cls.fingerprint = hashlib.sha256(cls.run_openssl('pkey','-pubin','-in',cls.key,'-outform','DER')).hexdigest()
    @classmethod
    def tearDownClass(cls): cls.work.cleanup()
    @staticmethod
    def run_openssl(*args):
        return subprocess.run(['openssl',*map(str,args)],check=True,capture_output=True,timeout=30).stdout
    def setUp(self):
        if self.jar.is_symlink(): self.jar.unlink()
        self.jar.write_bytes(b'synthetic non-executable artifact')
        self.manifest.write_text(f'{hashlib.sha256(self.jar.read_bytes()).hexdigest()}  {self.jar.name}\n')
        self.run_openssl('dgst','-sha256','-sign',self.private,'-out',self.signature,self.manifest)
    def run_verifier(self, **kw):
        options = dict(version='3.34.10',jar=self.jar,manifest=self.manifest,signature=self.signature,public_key=self.key,key_sha256=self.fingerprint,port=8080)
        options.update(kw)
        args=[sys.executable,str(VERIFIER),'--verify-only']
        for key,val in options.items(): args.extend(['--'+key.replace('_','-'),str(val)])
        return subprocess.run(args,capture_output=True,timeout=30)
    def test_signed(self): self.assertEqual(self.run_verifier().returncode,0)
    def test_tampered_jar(self):
        self.jar.write_bytes(b'tampered'); self.assertNotEqual(self.run_verifier().returncode,0)
    def test_tampered_manifest(self):
        self.manifest.write_text('0'*64+'  '+self.jar.name+'\n'); self.assertNotEqual(self.run_verifier().returncode,0)
    def test_tampered_signature(self):
        self.signature.write_bytes(b'wrong'); self.assertNotEqual(self.run_verifier().returncode,0)
    def test_wrong_trust_key(self): self.assertNotEqual(self.run_verifier(key_sha256='0'*64).returncode,0)
    def test_wrong_version(self): self.assertNotEqual(self.run_verifier(version='3.34.11').returncode,0)
    def test_latest_rejected(self): self.assertNotEqual(self.run_verifier(version='latest').returncode,0)
    def test_invalid_port(self): self.assertNotEqual(self.run_verifier(port=0).returncode,0)
    def test_symlink(self):
        copied=self.root/'target'; copied.write_bytes(self.jar.read_bytes()); self.jar.unlink(); self.jar.symlink_to(copied)
        self.assertNotEqual(self.run_verifier().returncode,0)
    def test_signed_wrong_filename(self):
        self.manifest.write_text(f'{hashlib.sha256(self.jar.read_bytes()).hexdigest()}  other.jar\n')
        self.run_openssl('dgst','-sha256','-sign',self.private,'-out',self.signature,self.manifest)
        self.assertNotEqual(self.run_verifier().returncode,0)
if __name__ == '__main__': unittest.main()
