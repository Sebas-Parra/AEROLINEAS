import pathlib,zipfile,os,re
folder=pathlib.Path("05. DOCUMENTACION/02. MANUAL TECNICO")
src=folder/"AEROLINEAS_GR09_24_DIAPOSITIVAS.pptx"
tmp=folder/"AEROLINEAS_GR09_24_CORREGIDA.tmp"
uri="http://schemas.openxmlformats.org/officeDocument/2006/relationships"
with zipfile.ZipFile(src) as z,zipfile.ZipFile(tmp,"w",zipfile.ZIP_DEFLATED) as out:
    for item in z.infolist():
        data=z.read(item.filename)
        if item.filename=="ppt/presentation.xml":
            s=data.decode("utf-8")
            pattern=r'xmlns:ns1="'+re.escape(uri)+r'"'
            s,count=re.subn(pattern,'xmlns:r="'+uri+'"',s)
            assert count==14, count
            s=s.replace(" ns1:id="," r:id=")
            data=s.encode("utf-8")
        out.writestr(item,data)
with zipfile.ZipFile(tmp) as z:
    assert z.testzip() is None
    import xml.etree.ElementTree as E
    root=E.fromstring(z.read("ppt/presentation.xml"))
    p="http://schemas.openxmlformats.org/presentationml/2006/main"
    entries=root.find("{"+p+"}sldIdLst")
    assert len(entries)==24 and all("{"+uri+"}id" in e.attrib for e in entries)
os.replace(tmp,src)
print("Prefijos de relaciones corregidos en 14 diapositivas.")
