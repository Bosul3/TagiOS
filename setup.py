import os,shutil
from PIL import Image,ImageDraw,ImageFilter
R='root'
def w(p,t,mode=0o644):
    p=R+p; os.makedirs(os.path.dirname(p),exist_ok=True); open(p,'w').write(t); os.chmod(p,mode)
os.makedirs(R+'/usr/share/tagi-browser',exist_ok=True); os.makedirs(R+'/usr/local/bin',exist_ok=True); os.makedirs(R+'/usr/share/pixmaps',exist_ok=True)
for f in ['home.html','search.html','youtube.js','blocklist.txt','logo.png']: shutil.copy('app/'+f,R+'/usr/share/tagi-browser/'+f)
shutil.copy('app/tagi-browser',R+'/usr/local/bin/tagi-browser'); os.chmod(R+'/usr/local/bin/tagi-browser',0o755)
logo=Image.open('app/logo.png').convert('RGBA'); logo.thumbnail((128,128))
ic=Image.new('RGBA',(128,128)); ic.paste(logo,((128-logo.width)//2,(128-logo.height)//2)); ic.save(R+'/usr/share/pixmaps/tagi-browser.png')
# fundal propriu
W,H=1920,1080; im=Image.new('RGB',(W,H)); d=ImageDraw.Draw(im)
for y in range(H):
    t=y/H; d.line([(0,y),(W,y)],fill=(int(214-60*t),int(234-50*t),int(252-20*t)))
for i,(c,cx,cy,r) in enumerate([((120,176,240),1150,900,620),((66,128,224),900,1060,500),((40,88,196),1130,1150,420),((96,190,214),1450,1180,400)]):
    m=Image.new('L',(W,H)); ImageDraw.Draw(m).ellipse([cx-r,cy-r,cx+r,cy+r],fill=215)
    im.paste(Image.new('RGB',(W,H),c),(0,0),m.filter(ImageFilter.GaussianBlur(2)))
os.makedirs(R+'/usr/share/backgrounds/tagios',exist_ok=True); im.save(R+'/usr/share/backgrounds/tagios/wall.png')
w('/usr/share/applications/tagi-browser.desktop','[Desktop Entry]\nType=Application\nName=Tagi Browser\nExec=tagi-browser %u\nIcon=tagi-browser\nCategories=Network;WebBrowser;\nMimeType=text/html;x-scheme-handler/http;x-scheme-handler/https;\n')
w('/etc/xdg/mimeapps.list','[Default Applications]\nx-scheme-handler/http=tagi-browser.desktop\nx-scheme-handler/https=tagi-browser.desktop\ntext/html=tagi-browser.desktop\n')
w('/usr/share/applications/tagi-store.desktop','[Desktop Entry]\nType=Application\nName=Store\nComment=Instaleaza aplicatii si jocuri\nExec=synaptic-pkexec\nIcon=system-software-install\nCategories=System;\n')
w('/etc/casper.conf','export USERNAME="tagi"\nexport USERFULLNAME="TagiOS"\nexport HOST="tagios"\nexport BUILD_SYSTEM="Ubuntu"\nexport FLAVOUR="TagiOS"\n')
w('/etc/lightdm/lightdm.conf.d/50-tagi.conf','[Seat:*]\nautologin-session=xfce\nuser-session=xfce\n')
S='/etc/skel/.config/xfce4/xfconf/xfce-perchannel-xml/'
def chan(n,body): w(S+n+'.xml','<?xml version="1.0" encoding="UTF-8"?>\n<channel name="%s" version="1.0">\n%s\n</channel>\n'%(n,body))
def p(n,t,v): return '<property name="%s" type="%s" value="%s"/>'%(n,t,v)
def g(n,*c): return '<property name="%s" type="empty">%s</property>'%(n,''.join(c))
def arr(n,items): return '<property name="%s" type="array">%s</property>'%(n,''.join('<value type="%s" value="%s"/>'%i for i in items))
chan('xsettings',g('Net',p('ThemeName','string','Arc'),p('IconThemeName','string','elementary-xfce'))+g('Gtk',p('FontName','string','DejaVu Sans 10')))
chan('xfwm4',g('general',p('theme','string','Arc'),p('button_layout','string','|HMC'),p('use_compositing','bool','false')))
def plug(i,name,*c): return '<property name="plugin-%d" type="string" value="%s">%s</property>'%(i,name,''.join(c))
sep=lambda i:plug(i,'separator',p('expand','bool','true'),p('style','uint','0'))
def launch(i,f):
    shutil.os.makedirs(R+'/etc/skel/.config/xfce4/panel/launcher-%d'%i,exist_ok=True)
    return plug(i,'launcher',arr('items',[('string',f)]))
plugins=[sep(1),plug(2,'whiskermenu'),launch(3,'tagi-browser.desktop'),launch(4,'thunar.desktop'),launch(5,'xfce4-terminal.desktop'),launch(6,'tagi-store.desktop'),
 plug(7,'tasklist',p('grouping','uint','1'),p('show-labels','bool','false'),p('flat-buttons','bool','true')),sep(8),plug(9,'systray'),plug(10,'pulseaudio'),plug(11,'clock',p('digital-layout','uint','3'),p('digital-time-format','string','%H:%M'))]
chan('xfce4-panel',p('configver','int','2')+arr('panels',[('int','1')])+'<property name="panels" type="array"><value type="int" value="1"/></property>' if False else
 p('configver','int','2')+'<property name="panels" type="array"><value type="int" value="1"/><property name="panel-1" type="empty">'+p('position','string','p=8;x=0;y=0')+p('length','uint','100')+p('position-locked','bool','true')+p('size','uint','44')+p('icon-size','uint','28')+arr('plugin-ids',[('int',str(i)) for i in range(1,12)])+'</property></property><property name="plugins" type="empty">'+''.join(plugins)+'</property>')
for f in ['tagi-browser','thunar','xfce4-terminal','tagi-store']: pass
w('/etc/skel/.config/xfce4/panel/whiskermenu-2.rc','button-icon=tagi-browser\nshow-button-title=false\nshow-button-icon=true\nfavorites=tagi-browser.desktop,thunar.desktop,xfce4-terminal.desktop,tagi-store.desktop,xfce-settings-manager.desktop,galculator.desktop,org.gnome.Mines.desktop,org.gnome.Sudoku.desktop\nview-mode=0\nposition-search-alternate=false\nmenu-width=520\nmenu-height=560\n')
