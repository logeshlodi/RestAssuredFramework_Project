# Fills in the contents page of a pandoc .docx with LibreOffice, then saves
# a .docx and a .pdf. Usage: python3 updtoc.py in.docx out.docx out.pdf
import sys, time, subprocess, uno, os
from com.sun.star.beans import PropertyValue
def prop(n,v):
    p=PropertyValue(); p.Name=n; p.Value=v; return p
src, out_docx, out_pdf = [os.path.abspath(a) for a in sys.argv[1:4]]
proc = subprocess.Popen(["soffice","--headless","--invisible","--norestore",
    "--accept=socket,host=127.0.0.1,port=2002;urp;","-env:UserInstallation=file:///tmp/lo_profile_toc"])
ctx=None
for _ in range(60):
    try:
        local=uno.getComponentContext()
        resolver=local.ServiceManager.createInstanceWithContext("com.sun.star.bridge.UnoUrlResolver", local)
        ctx=resolver.resolve("uno:socket,host=127.0.0.1,port=2002;urp;StarOffice.ComponentContext"); break
    except Exception: time.sleep(1)
smgr=ctx.ServiceManager
desktop=smgr.createInstanceWithContext("com.sun.star.frame.Desktop", ctx)
doc=desktop.loadComponentFromURL(uno.systemPathToFileUrl(src),"_blank",0,(prop("Hidden",True),))
idx=doc.getDocumentIndexes()
for i in range(idx.getCount()): idx.getByIndex(i).update()
doc.refresh()
idx=doc.getDocumentIndexes()
for i in range(idx.getCount()): idx.getByIndex(i).update()
doc.storeToURL(uno.systemPathToFileUrl(out_pdf),(prop("FilterName","writer_pdf_Export"),))
doc.storeToURL(uno.systemPathToFileUrl(out_docx),(prop("FilterName","MS Word 2007 XML"),))
print("indexes:", idx.getCount())
doc.close(True)
try: desktop.terminate()
except Exception: pass
proc.wait(timeout=30)
