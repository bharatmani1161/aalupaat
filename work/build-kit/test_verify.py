import unittest,tempfile,pathlib,struct
from verify import inspect
class Tests(unittest.TestCase):
 def check(self,data,valid):
  with tempfile.TemporaryDirectory() as d:
   p=pathlib.Path(d)/'test.img';p.write_bytes(data)
   if valid: self.assertTrue(inspect(p))
   else:
    with self.assertRaises(ValueError): inspect(p)
 def test_empty(self): self.check(b'',False)
 def test_text(self): self.check(b'x'*2048,False)
 def test_ext(self): self.check(bytes(1080)+b'\x53\xef',True)
 def test_erofs(self): self.check(bytes(1024)+b'\xe2\xe1\xf5\xe0',True)
 def sparse(self): return struct.pack('<I4H4I',0xed26ff3a,1,0,28,12,4096,1,1,0)+struct.pack('<2H2I',0xcac1,0,1,4108)+bytes(4096)
 def test_sparse(self): self.check(self.sparse(),True)
 def test_truncated(self): self.check(self.sparse()[:-1],False)
 def test_extra(self): self.check(self.sparse()+b'x',False)
if __name__=='__main__': unittest.main()
