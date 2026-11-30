package mc.bastion.bloom;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.boss.*;
import org.bukkit.command.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.inventory.*;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;
import java.io.*;
import java.util.*;
import java.util.regex.*;

public final class BloomDefense extends JavaPlugin implements Listener, TabExecutor {
    private final Map<UUID, Game> gamesByPlayer = new HashMap<>();
    private final List<Game> games = new ArrayList<>();
    private final List<Arena> arenas = new ArrayList<>();
    private final List<Queue> queues = new ArrayList<>();
    private final Map<UUID, Queue> queued = new HashMap<>();
    private final Map<UUID, Snapshot> snapshots = new HashMap<>();
    private final Map<UUID, Tower> selected = new HashMap<>();
    private final Set<UUID> internalTeleport = new HashSet<>();
    private World world;
    private YamlConfiguration lobbyData, holograms, lobbyMenus;
    private File lobbyFile;
    private boolean lobbyWritable=true;
    private NamespacedKey wandKey;
    private final Map<UUID,Location[]> corners=new HashMap<>();
    private final Map<UUID,String> standing=new HashMap<>();
    private final Map<String,TextDisplay> platformTags=new HashMap<>();
    private final Map<String,Platform> platforms=new LinkedHashMap<>();
    private NamespacedKey plantKey, entityKey, hotbarKey;
    private YamlConfiguration hotbar, collectionMenus;
    private YamlConfiguration data;
    private File dataFile;
    private YamlConfiguration tags;
    private final Map<UUID,TextDisplay> lobbyTags=new HashMap<>();
    private final Map<UUID,Long> tagResume=new HashMap<>();
    private long tick, engineNanos;
    private static final int Y=80, SIZE=30;
    private static final List<String> DIFF=List.of("facil","normal","dificil");
    @Override public void onEnable(){
        saveDefaultConfig(); getConfig().options().copyDefaults(true); if(!getConfig().getBoolean("visuals.scale-migrated-v04",false)){if(Math.abs(getConfig().getDouble("visuals.enemy-scale",.30)-.40)<.000001)getConfig().set("visuals.enemy-scale",.30);getConfig().set("visuals.scale-migrated-v04",true);} saveConfig(); plantKey=new NamespacedKey(this,"plant"); entityKey=new NamespacedKey(this,"visual");
        loadTags();
        dataFile=new File(getDataFolder(),"players.yml"); data=YamlConfiguration.loadConfiguration(dataFile); hotbarKey=new NamespacedKey(this,"lobby_item"); loadCollectionConfig();
        world=Bukkit.createWorld(new WorldCreator(getConfig().getString("world","bloom_prototype")).generator(new ChunkGenerator(){
            @Override public boolean shouldGenerateNoise(){return false;}
            @Override public boolean shouldGenerateSurface(){return false;}
            @Override public boolean shouldGenerateBedrock(){return false;}
            @Override public boolean shouldGenerateCaves(){return false;}
            @Override public boolean shouldGenerateDecorations(){return false;}
            @Override public boolean shouldGenerateMobs(){return false;}
            @Override public boolean shouldGenerateStructures(){return false;}
        }));
        if(world==null){getServer().getPluginManager().disablePlugin(this);return;}
        world.setGameRule(GameRule.DO_MOB_SPAWNING,false);world.setGameRule(GameRule.DO_DAYLIGHT_CYCLE,false);world.setGameRule(GameRule.DO_WEATHER_CYCLE,false);world.setTime(6000);world.setDifficulty(Difficulty.NORMAL);
        world.setSpawnFlags(false,false);
        for(Entity e:world.getEntities()) if(!(e instanceof Player))e.remove();
        Bukkit.getPluginManager().registerEvents(this,this);
        loadLobby();
        for(String c:List.of("bloom","acceptar","salir","spawn","lobby","plantas","equipamiento","perfil","enciclopedia")){Objects.requireNonNull(getCommand(c)).setExecutor(this);getCommand(c).setTabCompleter(this);}
        for(String d:DIFF)for(int n=1;n<=4;n++)queues.add(new Queue(n,d));
        Bukkit.getScheduler().runTaskTimer(this,this::step,1,1);
    }
    @Override public void onDisable(){for(Game g:new ArrayList<>(games))g.close();for(TextDisplay t:platformTags.values())t.remove();clearLobbyTags();saveData();}
    private World lobbyWorld(){Location l=lobbyData==null?null:readLobbyLocation("spawn");if(l!=null&&l.getWorld()!=null)return l.getWorld();World w=Bukkit.getWorld(getConfig().getString("lobby-world","spawn"));return w!=null?w:Bukkit.getWorlds().stream().filter(x->x!=world).findFirst().orElse(null);}
    private Location lobbySpawn(Location fallback){Location l=lobbyData==null?null:readLobbyLocation("spawn");if(l!=null&&l.getWorld()!=null)return l.clone();World w=lobbyWorld();return w==null?fallback:w.getSpawnLocation();}
    private boolean lobbyMob(Entity e){return e.getWorld()==lobbyWorld()&&e instanceof Mob&&!e.getPersistentDataContainer().has(entityKey,PersistentDataType.BYTE)&&!e.hasMetadata("NPC");}
    private void protectLobby(){World w=lobbyWorld();if(w==null)return;w.setGameRule(GameRule.DO_MOB_SPAWNING,false);w.setSpawnFlags(false,false);for(Entity e:w.getEntities())if(lobbyMob(e))e.remove();}
    private YamlConfiguration resourceYaml(String name){File f=new File(getDataFolder(),name);if(!f.exists())saveResource(name,false);YamlConfiguration y=YamlConfiguration.loadConfiguration(f);try(var in=getResource(name)){if(in!=null)y.setDefaults(YamlConfiguration.loadConfiguration(new InputStreamReader(in,java.nio.charset.StandardCharsets.UTF_8)));}catch(IOException ex){getLogger().warning(ex.toString());}return y;}
    private Location readLobbyLocation(String path){
        if(lobbyData==null)return null;
        Object value=lobbyData.get(path);
        if(value instanceof Location old)return old.isWorldLoaded()?old.clone():null;
        var section=lobbyData.getConfigurationSection(path);
        if(section==null)return null;
        String name=section.getString("world","");World w=Bukkit.getWorld(name);
        if(w==null)return null;
        if(!section.isDouble("x")&&!section.isInt("x")||!section.isDouble("y")&&!section.isInt("y")||!section.isDouble("z")&&!section.isInt("z"))return null;
        double x=section.getDouble("x"),y=section.getDouble("y"),z=section.getDouble("z");
        if(!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(z))return null;
        return new Location(w,x,y,z,(float)section.getDouble("yaw"),(float)section.getDouble("pitch"));
    }
    private void writeLobbyLocation(String path,Location l){
        lobbyData.set(path,null);lobbyData.set(path+".world",l.getWorld().getName());
        lobbyData.set(path+".x",l.getX());lobbyData.set(path+".y",l.getY());lobbyData.set(path+".z",l.getZ());
        lobbyData.set(path+".yaw",(double)l.getYaw());lobbyData.set(path+".pitch",(double)l.getPitch());
    }
    private void loadLobby(){
        wandKey=new NamespacedKey(this,"platform_wand");lobbyFile=new File(getDataFolder(),"lobby.yml");
        holograms=resourceYaml("holograms.yml");lobbyMenus=resourceYaml("lobby-menus.yml");migrateLobbyMenus();
        YamlConfiguration loaded=new YamlConfiguration();
        try{if(lobbyFile.exists())loaded.load(lobbyFile);}catch(Exception ex){lobbyWritable=false;getLogger().severe("No se pudo leer lobby.yml; no se sobrescribira: "+ex);if(lobbyData==null)lobbyData=new YamlConfiguration();return;}
        lobbyData=loaded;lobbyWritable=true;
        for(TextDisplay t:platformTags.values())t.remove();platformTags.clear();platforms.clear();standing.clear();
        restorePlatforms();
        boolean legacy=false;for(String d:DIFF)for(String end:List.of("a","b")){String key="platforms."+d+"."+end;Location l=readLobbyLocation(key);if(l!=null&&lobbyData.get(key) instanceof Location){writeLobbyLocation(key,l);legacy=true;}}
        Location oldSpawn=readLobbyLocation("spawn");if(oldSpawn!=null&&lobbyData.get("spawn") instanceof Location){writeLobbyLocation("spawn",oldSpawn);legacy=true;}if(legacy&&!saveLobby())getLogger().warning("Migracion de lobby pendiente; datos originales conservados si no se pudo escribir.");
        protectLobby();refreshPlatforms();
        getLogger().info("Plataformas recuperadas: "+platforms.size()+"/3 "+platforms.keySet());
    }
    private void restorePlatforms(){
        if(lobbyData==null)return;
        for(String d:DIFF){if(platforms.containsKey(d))continue;Location a=readLobbyLocation("platforms."+d+".a"),b=readLobbyLocation("platforms."+d+".b");
            if(a!=null&&b!=null&&a.getWorld().getUID().equals(b.getWorld().getUID()))platforms.put(d,new Platform(a,b));
        }
    }
    private boolean saveLobby(){
        if(!lobbyWritable)return false;
        try{
            var target=lobbyFile.toPath();var temp=target.resolveSibling("lobby.yml.tmp");var backup=target.resolveSibling("lobby.yml.bak");
            java.nio.file.Files.createDirectories(target.getParent());
            lobbyData.save(temp.toFile());
            if(java.nio.file.Files.exists(target))java.nio.file.Files.copy(target,backup,java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            try{java.nio.file.Files.move(temp,target,java.nio.file.StandardCopyOption.REPLACE_EXISTING,java.nio.file.StandardCopyOption.ATOMIC_MOVE);}catch(java.nio.file.AtomicMoveNotSupportedException ex){java.nio.file.Files.move(temp,target,java.nio.file.StandardCopyOption.REPLACE_EXISTING);}
            return true;
        }catch(IOException ex){getLogger().severe("No se pudo guardar lobby.yml: "+ex);return false;}
    }
    private String lm(String key,String... kv){String v=lobbyMenus.getString("messages."+key,key);for(int i=0;i+1<kv.length;i+=2)v=v.replace("{"+kv[i]+"}",kv[i+1]);return color(v);}
    private String difficultyName(String d){return lobbyMenus.getString("difficulty-names."+d,d);}
    private record Platform(Location a,Location b){boolean contains(Location l){return l.getWorld()==a.getWorld()&&l.getBlockX()>=Math.min(a.getBlockX(),b.getBlockX())&&l.getBlockX()<=Math.max(a.getBlockX(),b.getBlockX())&&l.getBlockZ()>=Math.min(a.getBlockZ(),b.getBlockZ())&&l.getBlockZ()<=Math.max(a.getBlockZ(),b.getBlockZ())&&l.getY()>=Math.min(a.getBlockY(),b.getBlockY())&&l.getY()<Math.max(a.getBlockY(),b.getBlockY())+3;}Location center(){return new Location(a.getWorld(),(a.getBlockX()+b.getBlockX()+1)/2.0,Math.max(a.getBlockY(),b.getBlockY())+1,(a.getBlockZ()+b.getBlockZ()+1)/2.0);}}
    private void refreshPlatforms(){for(TextDisplay t:platformTags.values())t.remove();platformTags.clear();ensurePlatforms();}
    private void ensurePlatforms(){for(var entry:platforms.entrySet()){String d=entry.getKey();if(!holograms.getBoolean(d+".enabled",true))continue; TextDisplay existing=platformTags.get(d);if(existing!=null&&existing.isValid())continue;Location loc=entry.getValue().center().add(0,holograms.getDouble(d+".height",2),0);if(!loc.getWorld().isChunkLoaded(loc.getBlockX()>>4,loc.getBlockZ()>>4))continue;String text=holograms.getString(d+".format",d).replace("{waves}",""+cfg("difficulties."+d+".waves",20)).replace("{reward}",""+cfg("difficulties."+d+".seed-coins",150));TextDisplay t=loc.getWorld().spawn(loc,TextDisplay.class,e->{mark(e);e.setGravity(false);e.setBillboard(Display.Billboard.CENTER);e.setDefaultBackground(false);e.setBackgroundColor(Color.fromARGB(0,0,0,0));e.setShadowed(true);e.setText(color(text));float scale=(float)holograms.getDouble(d+".scale",1);var tr=e.getTransformation();tr.getScale().set(scale,scale,scale);e.setTransformation(tr);e.setViewRange((float)holograms.getDouble(d+".view-range",1));});platformTags.put(d,t);}}
    private Queue queue(String d,int n){return queues.stream().filter(q->q.capacity==n&&q.difficulty.equals(d)).findFirst().orElseThrow();}
    private void platformCommand(Player p,String[] a){if(a.length<2){p.sendMessage("/bloom plataforma wand|crear|eliminar|lista");return;}switch(a[1]){case "wand"->{ItemStack i=new ItemStack(Material.GOLDEN_AXE);var meta=i.getItemMeta();meta.setDisplayName(lm("wand-name"));meta.getPersistentDataContainer().set(wandKey,PersistentDataType.BYTE,(byte)1);i.setItemMeta(meta);p.getInventory().addItem(i);}case "crear"->{if(a.length!=3||!DIFF.contains(a[2]))return;Location[] c=corners.get(p.getUniqueId());if(c==null||c[0]==null||c[1]==null||c[0].getWorld()!=c[1].getWorld()||c[0].getWorld()!=lobbyWorld()){p.sendMessage(lm("select-first"));return;}if(!lobbyWritable){p.sendMessage(lm("save-error"));return;}writeLobbyLocation("platforms."+a[2]+".a",c[0]);writeLobbyLocation("platforms."+a[2]+".b",c[1]);if(!saveLobby()){loadLobby();p.sendMessage(lm("save-error"));return;}platforms.put(a[2],new Platform(c[0],c[1]));refreshPlatforms();p.sendMessage(lm("platform-saved","difficulty",a[2]));}case "eliminar"->{if(a.length!=3||!DIFF.contains(a[2]))return;if(!lobbyWritable){p.sendMessage(lm("save-error"));return;}lobbyData.set("platforms."+a[2],null);if(!saveLobby()){loadLobby();p.sendMessage(lm("save-error"));return;}platforms.remove(a[2]);refreshPlatforms();}case "lista"->{p.sendMessage(color("&aPlataformas: &f"+platforms.size()+"/3"));for(String d:DIFF){Platform pl=platforms.get(d);p.sendMessage(color(pl==null?"&c"+d+": no registrada":"&a"+d+": &f"+pl.a().getWorld().getName()+" ["+pl.a().getBlockX()+", "+pl.a().getBlockY()+", "+pl.a().getBlockZ()+"] - ["+pl.b().getBlockX()+", "+pl.b().getBlockY()+", "+pl.b().getBlockZ()+"]"));}}}}
    private void selectCorner(PlayerInteractEvent e){Player p=e.getPlayer();ItemStack i=e.getItem();if(!p.isOp()||e.getHand()!=EquipmentSlot.HAND||i==null||!i.hasItemMeta()||!i.getItemMeta().getPersistentDataContainer().has(wandKey,PersistentDataType.BYTE)||e.getClickedBlock()==null)return;int n=switch(e.getAction()){case LEFT_CLICK_BLOCK->0;case RIGHT_CLICK_BLOCK->1;default->-1;};if(n<0)return;e.setCancelled(true);corners.computeIfAbsent(p.getUniqueId(),x->new Location[2])[n]=e.getClickedBlock().getLocation();p.sendMessage(lm("corner","number",""+(n+1)));}
    private void lobbyMove(PlayerMoveEvent e){Player p=e.getPlayer();Location l=e.getTo();UUID u=p.getUniqueId();if(l.getWorld()==lobbyWorld()&&l.getY()<getConfig().getDouble("lobby-void-y",-32)){e.setTo(lobbySpawn(l));return;}if(e.getFrom().getWorld()==l.getWorld()&&e.getFrom().getX()==l.getX()&&e.getFrom().getY()==l.getY()&&e.getFrom().getZ()==l.getZ())return;String d=null;for(var entry:platforms.entrySet())if(entry.getValue().contains(l)){d=entry.getKey();break;}String before=standing.get(u);if(d==null){standing.remove(u);return;}standing.put(u,d);if(d.equals(before)||queued.containsKey(u))return;String chosen=d;Bukkit.getScheduler().runTask(this,()->{if(p.isOnline()&&chosen.equals(standing.get(u))&&!gamesByPlayer.containsKey(u)&&!queued.containsKey(u))openQueue(p,chosen);});}
    private int queueSize(){return Math.max(9,Math.min(54,9*((lobbyMenus.getInt("size",45)+8)/9)));}
    private int modeSlot(int n){return lobbyMenus.getInt("modes."+n+".slot",17+n*2);}
    private int closeSlot(){return lobbyMenus.getInt("close.slot",40);}
    private void migrateLobbyMenus(){
        if(!lobbyMenus.contains("size",true)){
            boolean old=true;for(int n=1;n<=4;n++)old &= lobbyMenus.getInt("modes."+n+".slot")==9+n*2;
            if(old)for(int n=1;n<=4;n++)lobbyMenus.set("modes."+n+".slot",17+n*2);
            lobbyMenus.set("size",45);
        }
        for(int n=1;n<=4;n++){String k="modes."+n;String url=lobbyMenus.getString(k+".texture-url","");if(url.isBlank()&&"PLAYER_HEAD".equals(lobbyMenus.getString(k+".material","PLAYER_HEAD"))){lobbyMenus.set(k+".texture-url",lobbyMenus.getDefaults().getString(k+".texture-url"));if(lobbyMenus.getInt(k+".amount",n)==n)lobbyMenus.set(k+".amount",1);}}
        lobbyMenus.options().copyDefaults(true);
        try{lobbyMenus.save(new File(getDataFolder(),"lobby-menus.yml"));}catch(IOException ex){getLogger().warning(ex.toString());}
    }
    private Material menuMaterial(String key,Material fallback){Material m=Material.matchMaterial(lobbyMenus.getString(key,fallback.name()));return m!=null&&m.isItem()&&!m.isAir()?m:fallback;}
    private net.kyori.adventure.text.Component menuText(String value){return net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacySection().deserialize(color(value)).decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC,false);}
    private ItemStack lobbyItem(Material material,String name,List<String> lore,int amount){ItemStack i=new ItemStack(material,Math.max(1,Math.min(material.getMaxStackSize(),amount)));var m=i.getItemMeta();m.displayName(menuText(name));m.lore(lore.stream().map(this::menuText).toList());i.setItemMeta(m);return i;}
    private void openQueue(Player p,String d){
        if(!unlocked(p.getUniqueId(),d)){tell(p,"locked","player",p.getName(),"difficulty",difficultyName(d));return;}
        Inventory inv=Bukkit.createInventory(new Menu("queue:"+d),queueSize(),color(lobbyMenus.getString("title","&aSelecciona modalidad").replace("{difficulty}",difficultyName(d))));
        if(lobbyMenus.getBoolean("decoration.enabled",true))for(int slot=0;slot<inv.getSize();slot++){
            boolean corner=slot==0||slot==8||slot==inv.getSize()-9||slot==inv.getSize()-1;
            if(corner||slot<9||slot>=inv.getSize()-9||slot%9==0||slot%9==8){String key=corner?"decoration.corners."+d:"decoration.border";inv.setItem(slot,lobbyItem(menuMaterial(key,Material.GRAY_STAINED_GLASS_PANE),lobbyMenus.getString("decoration.name"," "),List.of(),1));}
        }
        for(int n=1;n<=4;n++){
            Queue q=queue(d,n);String k="modes."+n;int slot=modeSlot(n);if(slot<0||slot>=inv.getSize())continue;
            String name=lobbyMenus.getString(k+".name",List.of("SOLO","DUO","TRIO","SQUAD").get(n-1));
            List<String> lore=lobbyMenus.getStringList(k+".lore").stream().map(x->x.replace("{players}",""+q.members.size()).replace("{capacity}",""+q.capacity)).toList();
            ItemStack item=lobbyItem(menuMaterial(k+".material",Material.PLAYER_HEAD),name,lore,lobbyMenus.getInt(k+".amount",n));
            if(item.getItemMeta() instanceof org.bukkit.inventory.meta.SkullMeta skull){
                String url=lobbyMenus.getString(k+".texture-url","");
                try{if(!url.isBlank()){
                    java.net.URI uri=java.net.URI.create(url);if(!"https".equals(uri.getScheme())||!"textures.minecraft.net".equalsIgnoreCase(uri.getHost())||!uri.getPath().matches("/texture/[a-fA-F0-9]+"))throw new IllegalArgumentException("URL de textura inválida");
                    var profile=Bukkit.createPlayerProfile(UUID.nameUUIDFromBytes(url.getBytes(java.nio.charset.StandardCharsets.UTF_8)));var textures=profile.getTextures();textures.setSkin(uri.toURL());profile.setTextures(textures);skull.setOwnerProfile(profile);
                }else skull.setOwningPlayer(p);}catch(Exception ex){skull.setOwningPlayer(p);}item.setItemMeta(skull);
            }
            inv.setItem(slot,item);
        }
        if(closeSlot()>=0&&closeSlot()<inv.getSize())inv.setItem(closeSlot(),lobbyItem(menuMaterial("close.material",Material.BARRIER),lobbyMenus.getString("close.name","&cCerrar"),lobbyMenus.getStringList("close.lore"),1));
        p.openInventory(inv);
    }
    private void lobbyClick(InventoryClickEvent e,Player p){if(!(e.getView().getTopInventory().getHolder() instanceof Menu m)||!m.kind.startsWith("queue:"))return;e.setCancelled(true);String d=m.kind.substring(6);if(!DIFF.contains(d)||queued.containsKey(p.getUniqueId())||e.getRawSlot()<0||e.getRawSlot()>=e.getView().getTopInventory().getSize())return;if(e.getRawSlot()==closeSlot()){Bukkit.getScheduler().runTask(this,()->p.closeInventory());return;}for(int n=1;n<=4;n++)if(e.getRawSlot()==modeSlot(n)){int capacity=n;Bukkit.getScheduler().runTask(this,()->{if(!p.isOnline()||gamesByPlayer.containsKey(p.getUniqueId())||queued.containsKey(p.getUniqueId()))return;p.closeInventory();try{p.playSound(p.getLocation(),lobbyMenus.getString("select-sound","minecraft:ui.button.click"),1,1);}catch(IllegalArgumentException ignored){}queue(d,capacity).join(p,d);});break;}}
    @EventHandler public void lobbyDrag(InventoryDragEvent e){if(e.getView().getTopInventory().getHolder() instanceof Menu m&&m.kind.startsWith("queue:"))e.setCancelled(true);}
    @EventHandler public void joinLobby(PlayerJoinEvent e){Player p=e.getPlayer();Bukkit.getScheduler().runTask(this,()->{if(p.isOnline()&&!gamesByPlayer.containsKey(p.getUniqueId())){tp(p,lobbySpawn(p.getLocation()));giveHotbar(p);}});}
    @EventHandler public void lobbyRespawn(PlayerRespawnEvent e){if(!gamesByPlayer.containsKey(e.getPlayer().getUniqueId()))e.setRespawnLocation(lobbySpawn(e.getRespawnLocation()));}
    private void saveData(){if(data==null)return;try{data.save(dataFile);}catch(IOException ex){getLogger().warning(ex.toString());}}
    private int cfg(String k,int d){return getConfig().getInt(k,d);} private double num(String k,double d){return getConfig().getDouble(k,d);}
    private String color(String s){Matcher m=Pattern.compile("&#([A-Fa-f0-9]{6})").matcher(s);StringBuffer b=new StringBuffer();while(m.find()){StringBuilder h=new StringBuilder("§x");for(char c:m.group(1).toCharArray())h.append('§').append(c);m.appendReplacement(b,Matcher.quoteReplacement(h.toString()));}m.appendTail(b);return ChatColor.translateAlternateColorCodes('&',b.toString());}
    private String msg(String k,String... kv){String s=getConfig().getString("messages."+k,k);for(int i=0;i+1<kv.length;i+=2)s=s.replace("{"+kv[i]+"}",kv[i+1]);return color(s);}
    private void action(Player p,String s){p.sendActionBar(net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacySection().deserialize(s));}
    private void tell(Player p,String k,String... kv){p.sendMessage(msg("prefix")+msg(k,kv));}
    private boolean unlocked(UUID u,String diff){return diff.equals("facil")||data.getInt(u+".wins."+(diff.equals("normal")?"facil":"normal"))>0;}
    private void tp(Player p,Location l){detachTravel(p);internalTeleport.add(p.getUniqueId());try{if(!p.teleport(l))getLogger().warning("Teleport rechazado: "+p.getName());}finally{internalTeleport.remove(p.getUniqueId());}}
    private void detachTravel(Player p){removeTag(lobbyTags.remove(p.getUniqueId()));tagResume.put(p.getUniqueId(),tick+Math.max(1,tags.getInt("lobby.remount-delay-ticks",5)));Game g=gamesByPlayer.get(p.getUniqueId());if(g!=null){removeTag(g.playerTags.remove(p.getUniqueId()));tagResume.put(p.getUniqueId(),tick+Math.max(1,tags.getInt("player.remount-delay-ticks",5)));}}
    private void clearLobbyTags(){for(TextDisplay d:lobbyTags.values())removeTag(d);lobbyTags.clear();}
    private void updateLobbyTags(){
        lobbyTags.entrySet().removeIf(entry->{Player p=Bukkit.getPlayer(entry.getKey());if(p==null||p.getWorld()!=lobbyWorld()||gamesByPlayer.containsKey(entry.getKey())||!tags.getBoolean("lobby.enabled",true)){removeTag(entry.getValue());return true;}return false;});
        if(!tags.getBoolean("lobby.enabled",true))return;
        World lobby=lobbyWorld();if(lobby==null)return;
        for(Player p:lobby.getPlayers()){
            UUID u=p.getUniqueId();if(gamesByPlayer.containsKey(u)||p.isDead()||tick<tagResume.getOrDefault(u,0L))continue;tagResume.remove(u);
            TextDisplay tag=lobbyTags.get(u);
            String text=color(formatTag("lobby.format","plants",""+collectionCount(u),"capacity",""+data.getInt(u+".collection-capacity",200),"coins",""+data.getInt(u+".seed-coins",0),"level",""+data.getInt(u+".level",1),"player",p.getName()));
            if(tag==null||!tag.isValid()||!p.equals(tag.getVehicle())){removeTag(tag);tag=mountedTag(p,"lobby",(float)tags.getDouble("lobby.passenger-height-offset",.2),text);if(tag!=null)lobbyTags.put(u,tag);else lobbyTags.remove(u);}else if(!text.equals(tag.getText()))tag.setText(text);
        }
    }
    private void removeTag(TextDisplay d){if(d!=null){Entity v=d.getVehicle();if(v!=null)v.removePassenger(d);d.remove();}}
    private void loadTags(){File f=new File(getDataFolder(),"nametags.yml");boolean fresh=!f.exists();if(fresh)saveResource("nametags.yml",false);tags=YamlConfiguration.loadConfiguration(f);try(var in=getResource("nametags.yml")){if(in!=null)tags.setDefaults(YamlConfiguration.loadConfiguration(new InputStreamReader(in,java.nio.charset.StandardCharsets.UTF_8)));}catch(IOException ex){getLogger().warning(ex.toString());}if(!tags.contains("lobby",true)){tags.options().copyDefaults(true);try{tags.save(f);}catch(IOException ex){getLogger().warning(ex.toString());}}if(fresh){tags.set("player.format",getConfig().getString("player-tag.format",tags.getString("player.format")));tags.set("player.scale",num("player-tag.scale",1));tags.set("player.view-range",num("player-tag.view-range",1));tags.set("enemy.view-range",num("visuals.enemy-tag-view-range",1));tags.set("plant.height-offset",num("visuals.plant-label-offset",.4));tags.set("plant.damage-line",getConfig().getString("visuals.plant-damage-line","&cDaño: &f{damage}"));try{tags.save(f);}catch(IOException ex){getLogger().warning(ex.toString());}}}
    private String formatTag(String key,String... kv){String value=tags.getString(key,"");for(int i=0;i+1<kv.length;i+=2)value=value.replace("{"+kv[i]+"}",kv[i+1]);return value;}
    private void styleTag(TextDisplay d,String key,float offset){float scale=(float)Math.max(.05,tags.getDouble(key+".scale",1));var tr=d.getTransformation();tr.getScale().set(scale,scale,scale);tr.getTranslation().set(0,offset,0);d.setTransformation(tr);d.setViewRange((float)Math.max(.01,tags.getDouble(key+".view-range",1)));d.setShadowed(tags.getBoolean(key+".shadow",true));d.setDefaultBackground(tags.getBoolean(key+".background",false));d.setInterpolationDuration(0);}
    private TextDisplay mountedTag(Entity vehicle,String key,float offset,String text){TextDisplay d=label(vehicle.getLocation(),text);styleTag(d,key,offset);if(!vehicle.addPassenger(d)){d.remove();return null;}return d;}

    private record Snapshot(Location loc, ItemStack[] items, GameMode mode, boolean flight, boolean flying, int food, float saturation, float exhaustion, double health, int slot, int level, float exp){
        Snapshot(Player p){this(p.getLocation(),p.getInventory().getContents(),p.getGameMode(),p.getAllowFlight(),p.isFlying(),p.getFoodLevel(),p.getSaturation(),p.getExhaustion(),p.getHealth(),p.getInventory().getHeldItemSlot(),p.getLevel(),p.getExp());}
        void restore(Player p){p.getInventory().setContents(items);p.setGameMode(mode);p.setAllowFlight(flight);if(flight)p.setFlying(flying);p.setFoodLevel(food);p.setSaturation(saturation);p.setExhaustion(exhaustion);p.setHealth(Math.min(health,p.getMaxHealth()));p.getInventory().setHeldItemSlot(slot);p.setLevel(level);p.setExp(exp);}
    }
    private void leaveQueue(UUID u){Queue q=queued.remove(u);if(q!=null){q.members.remove(u);if(q.members.isEmpty()){q.diff=null;q.end=0;}}}
    private final class Queue{
        final int capacity;final String difficulty;final LinkedHashSet<UUID> members=new LinkedHashSet<>();String diff;long end;
        Queue(int n,String d){capacity=n;difficulty=d;}
        void join(Player p,String d){UUID u=p.getUniqueId();if(gamesByPlayer.containsKey(u)||queued.get(u)==this||!difficulty.equals(d))return;if(diff!=null&&!diff.equals(d)){p.sendMessage("Sala ocupada: "+diff);return;}if(equipped(u).isEmpty()){p.sendMessage(color(cm("empty-equipment","&cEquipa al menos una planta con /equipamiento.")));return;}if(!unlocked(u,d)){tell(p,"locked","player",p.getName(),"difficulty",d);return;}if(members.size()>=capacity){tell(p,"full");return;}leaveQueue(u);if(members.isEmpty()){diff=d;end=tick+20L*cfg("queue-seconds",15);}members.add(u);queued.put(u,this);if(members.size()==capacity)end=Math.min(end,tick+20L*cfg("full-queue-seconds",5));}
        void update(){if(members.isEmpty())return;if(tick%20==0)for(UUID u:members){Player p=Bukkit.getPlayer(u);if(p!=null)action(p,color("&aBloom &7| &f"+diff+" &7| &e"+members.size()+"/"+capacity+" &7| &f"+Math.max(0,(end-tick+19)/20)+"s"));}if(tick>=end){List<Player> ps=members.stream().map(Bukkit::getPlayer).filter(Objects::nonNull).toList();String d=diff;for(UUID u:new ArrayList<>(members))leaveQueue(u);if(!ps.isEmpty())start(ps,d);}}
    }
    private final class Arena{
        final int x,z;boolean busy;final List<Location> path=new ArrayList<>();final Set<Long> chunks=new HashSet<>();
        Arena(int i){x=(i%16)*64;z=(i/16)*64;for(int a=0;a<SIZE;a++)for(int b=0;b<SIZE;b++)world.getBlockAt(x+a,Y,z+b).setType(Material.GRASS_BLOCK,false);
            for(int a=2;a<=26;a++)point(a,4);for(int b=5;b<=14;b++)point(26,b);for(int a=25;a>=4;a--)point(a,14);for(int b=15;b<=24;b++)point(4,b);for(int a=5;a<=26;a++)point(a,24);
            world.getBlockAt(x+27,Y+1,z+24).setType(Material.FLOWER_POT,false);world.getBlockAt(x+27,Y+2,z+24).setType(Material.AIR,false);
        }
        void point(int a,int b){world.getBlockAt(x+a,Y,z+b).setType(Material.DIRT_PATH,false);path.add(new Location(world,x+a+.5,Y+1,z+b+.5));}
        Location spawn(){return new Location(world,x+15.5,Y+1,z+18.5);}
        boolean inside(Location l){return l.getWorld()==world&&l.getX()>=x&&l.getX()<x+SIZE&&l.getZ()>=z&&l.getZ()<z+SIZE&&l.getY()>=Y&&l.getY()<Y+15;}
        void hold(){busy=true;for(int a=x>>4;a<=(x+SIZE-1)>>4;a++)for(int b=z>>4;b<=(z+SIZE-1)>>4;b++){world.addPluginChunkTicket(a,b,BloomDefense.this);chunks.add(((long)a<<32)|(b&0xffffffffL));}}
        void cleanForeign(){for(long k:chunks){int cx=(int)(k>>32),cz=(int)k;if(!world.isChunkLoaded(cx,cz))continue;for(Entity e:world.getChunkAt(cx,cz).getEntities())if(foreign(e))e.remove();}}
        void release(){busy=false;for(long k:chunks)world.removePluginChunkTicket((int)(k>>32),(int)k,BloomDefense.this);chunks.clear();}
    }
    private Arena acquire(){for(Arena a:arenas)if(!a.busy){a.hold();return a;}Arena a=new Arena(arenas.size());arenas.add(a);a.hold();return a;}
    private void start(List<Player> ps,String diff){start(ps,diff,false);}
    private void start(List<Player> ps,String diff,boolean test){Game g=new Game(acquire(),diff,test);games.add(g);for(Player p:ps){UUID u=p.getUniqueId();snapshots.put(u,new Snapshot(p));gamesByPlayer.put(u,g);g.members.put(u,cfg("starting-money",500));p.setGameMode(GameMode.ADVENTURE);p.setFlying(false);p.setAllowFlight(false);p.setFoodLevel(20);p.getInventory().clear();g.kit(p);tp(p,g.arena.spawn());g.base.addPlayer(p);g.waves.addPlayer(p);}g.prepare();}
    private void mark(Entity e){e.setPersistent(false);e.getPersistentDataContainer().set(entityKey,PersistentDataType.BYTE,(byte)1);}
    private TextDisplay label(Location l,String text){return l.getWorld().spawn(l,TextDisplay.class,e->{mark(e);e.setGravity(false);e.setInvulnerable(true);e.setBillboard(Display.Billboard.CENTER);e.setTeleportDuration(0);e.setDefaultBackground(false);e.setBackgroundColor(Color.fromARGB(0,0,0,0));e.setSeeThrough(false);e.setShadowed(true);e.setText(color(text));});}
    private double enemyScale(){return Math.max(.1,Math.min(2,num("visuals.enemy-scale",.30)));}
    private final class Enemy{
        final Zombie display;TextDisplay tag;final double max;double hp,progress;final int wave;final boolean boss;
        Enemy(Game g,double h,int w,boolean boss){max=hp=h;wave=w;this.boss=boss;Location l=g.arena.path.getFirst().clone();display=world.spawn(l,Zombie.class,e->{mark(e);e.setAdult();e.setAI(false);e.setGravity(false);e.setInvulnerable(true);e.setSilent(true);e.setCollidable(false);e.setCanPickupItems(false);e.setRemoveWhenFarAway(false);e.getEquipment().clear();var scale=e.getAttribute(org.bukkit.attribute.Attribute.SCALE);if(scale!=null)scale.setBaseValue(visualScale());});ensureTag();}
        double visualScale(){return boss?enemyScale()*num("test.boss-scale-multiplier",1.8):enemyScale();}
        double height(){return 1.95*visualScale()+num("visuals.enemy-label-offset",.35);}
        String text(){double f=Math.max(0,Math.min(1,hp/max));String c=tags.getString("enemy.colors."+(f>.75?"high":f>.5?"medium":f>.25?"low":"critical"),"&a");int n=(int)Math.ceil(f*10);String name=boss?getConfig().getString("test.boss-name","Zombie gigante"):getConfig().getString("visuals.enemy-name","Zombie");String symbol=tags.getString("enemy.bar-symbol","▮");return formatTag("enemy.format","name",name,"color",c,"hp",""+(int)Math.ceil(hp),"max_hp",""+(int)Math.ceil(max),"bar",c+symbol.repeat(n)+"&8"+symbol.repeat(10-n));}
        void ensureTag(){if(!tags.getBoolean("enemy.enabled",true)){removeTag(tag);tag=null;return;}if(tag!=null&&tag.isValid()&&display.equals(tag.getVehicle()))return;removeTag(tag);tag=mountedTag(display,"enemy",(float)tags.getDouble("enemy.passenger-height-offset",.05),text());}
        void move(Location l){display.teleport(l);if(tag==null||!tag.isValid()||!display.equals(tag.getVehicle())){if(tick%10==0)ensureTag();}}
        void refresh(){if(tag!=null)tag.setText(color(text()));}
        void remove(){removeTag(tag);display.remove();}

    }
    private final class Tower{
        final UUID owner;final String type;final String unit;final Location loc;final ItemDisplay display;final TextDisplay tag;int level=1,invested,kills;double damage;long next;
        Tower(UUID u,String type,Location l){owner=u;this.unit=type;this.type=baseType(type);if(isShiny(unit))level=cfg(key("max-level"),5);loc=l;invested=cost();Material mat=Material.matchMaterial(getConfig().getString(key("material"),"SUNFLOWER"));display=world.spawn(l.clone().add(0,.45,0),ItemDisplay.class,e->{mark(e);e.setGravity(false);e.setInvulnerable(true);e.setItemStack(new ItemStack(mat==null?Material.SUNFLOWER:mat));e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);e.setTeleportDuration(2);});tag=label(l.clone().add(0,1.2,0),"");tag.setVisibleByDefault(false);refresh();}
        String key(String k){return "plants."+type+"."+k;}int cost(){return cfg(key("cost"),100);}int upgrade(){return cfg(key("upgrade-cost"),100)*level;}
        double attackDamage(){return Math.max(0,num(key("damage"),15)*(1+.5*(level-1)));}
        double size(){return Math.max(.1,num(key("visual-scale"),.85)*(1+num("visuals.growth-per-level",.08)*(level-1)));}
        void refresh(){float f=(float)size();var tr=display.getTransformation();tr.getScale().set(f,f,f);display.setTransformation(tr);Location l=display.getLocation();l.setY(loc.getY()+f*.5);display.teleport(l);tag.teleport(loc.clone().add(0,f+tags.getDouble("plant.height-offset",.4),0));styleTag(tag,"plant",0);String name=Bukkit.getOfflinePlayer(owner).getName();String damage=formatTag("plant.damage-line","damage",java.math.BigDecimal.valueOf(attackDamage()).stripTrailingZeros().toPlainString());tag.setText(color(formatTag("plant.format","name",type,"rarity",getConfig().getString(key("rarity"),"&7COMÚN"),"level",""+level,"max_level",""+cfg(key("max-level"),5),"damage_line",damage,"owner",name==null?"?":name)));}
        void face(Location target){Location l=display.getLocation();Vector d=target.toVector().subtract(l.toVector());d.setY(0);if(d.lengthSquared()>.001){l.setDirection(d);display.teleport(l);}}
        void remove(){display.remove();tag.remove();}
    }
    private record Effect(TextDisplay display,long expires){}
    private final class Game{
        final Map<UUID,TextDisplay> playerTags=new HashMap<>();final List<Effect> effects=new ArrayList<>();final Map<UUID,Tower> looked=new HashMap<>();final Arena arena;final String diff;final int total;final boolean test;Enemy activeBoss;final BossBar bossBar=Bukkit.createBossBar("Jefe",BarColor.RED,BarStyle.SOLID);final LinkedHashMap<UUID,Integer> members=new LinkedHashMap<>();final List<Tower> towers=new ArrayList<>();final List<Enemy> enemies=new ArrayList<>();final Set<UUID> votes=new HashSet<>(), replay=new HashSet<>();String voteToken;final Map<Integer,Integer> pending=new HashMap<>();final Set<Integer> rewarded=new HashSet<>();final BossBar base=Bukkit.createBossBar("Base",BarColor.GREEN,BarStyle.SOLID),waves=Bukkit.createBossBar("Oleada",BarColor.YELLOW,BarStyle.SOLID);int wave,completed;double hp,maxHp,scale;long end,nextSpawn;boolean results,won,closed;int spawning;
        Game(Arena a,String d,boolean test){arena=a;diff=d;this.test=test;total=Math.max(1,test?cfg("test.waves",5):cfg("difficulties."+d+".waves",20));}
        void kit(Player p){int slot=0;var section=getConfig().getConfigurationSection("plants");if(section==null)return;for(String unit:test?new ArrayList<>(section.getKeys(false)):equipped(p.getUniqueId())){if(slot>=7)break;String type=baseType(unit);if(!section.contains(type))continue;Material m=Material.matchMaterial(getConfig().getString("plants."+type+".material","SUNFLOWER"));ItemStack item=new ItemStack(m==null?Material.SUNFLOWER:m);var meta=item.getItemMeta();meta.setDisplayName(color("&a"+type));meta.getPersistentDataContainer().set(plantKey,PersistentDataType.STRING,unit);if(isShiny(unit))meta.setDisplayName(color("&6SHINY &a"+type));item.setItemMeta(meta);p.getInventory().setItem(slot++,item);}}
        void prepare(){arena.cleanForeign();voteToken=UUID.randomUUID().toString();wave=completed=spawning=0;results=won=false;votes.clear();replay.clear();pending.clear();rewarded.clear();maxHp=hp=cfg("base-health",100);List<Double> factors=getConfig().getDoubleList("scaling");scale=factors.size()>=members.size()?factors.get(members.size()-1):1;end=tick+20L*cfg("preparation-seconds",20);bars();for(UUID u:members.keySet()){Player p=Bukkit.getPlayer(u);if(p!=null)votePrompt(p,true);}}
        void bars(){base.setTitle(color("&aBASE: "+(int)Math.ceil(hp)+"/"+(int)maxHp+" HP"));base.setProgress(Math.max(0,Math.min(1,hp/maxHp)));waves.setTitle(color("&eOLEADA "+wave+"/"+total));waves.setProgress(Math.max(0,Math.min(1,(double)wave/total)));}
        void begin(){if(wave>=total||results)return;wave++;voteToken=UUID.randomUUID().toString();votes.clear();spawning=4+wave*2;pending.put(wave,spawning);nextSpawn=tick;bars();}
        int needed(){return members.size()/2+1;}
        boolean canVote(){return !closed&&!results&&wave<total&&(wave==0||spawning==0);}
        void votePrompt(Player p,boolean preparation){
            tell(p,preparation?"vote-preparation":"vote-skip","seconds",""+cfg("preparation-seconds",20));
            var serializer=net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacySection();
            var button=serializer.deserialize(msg(preparation?"vote-start-button":"vote-skip-button"))
                .clickEvent(net.kyori.adventure.text.event.ClickEvent.runCommand("/accept "+voteToken))
                .hoverEvent(net.kyori.adventure.text.event.HoverEvent.showText(serializer.deserialize(msg("vote-hover"))));
            p.sendMessage(button.append(serializer.deserialize(msg("vote-counter","votes",""+votes.size(),"required",""+needed()))));
            p.sendMessage(msg("vote-help"));
        }
        void vote(UUID u,String token){Player sender=Bukkit.getPlayer(u);if(!canVote()||!members.containsKey(u)||(token!=null&&!token.equals(voteToken))){if(sender!=null)tell(sender,"vote-unavailable");return;}if(!votes.add(u)){if(sender!=null)tell(sender,"vote-duplicate");return;}for(UUID id:members.keySet()){Player p=Bukkit.getPlayer(id);if(p!=null)tell(p,"vote","votes",""+votes.size(),"required",""+needed());}if(votes.size()>=needed())begin();}
        void credit(UUID u,int amount){members.computeIfPresent(u,(k,v)->(int)Math.min(Integer.MAX_VALUE,(long)v+Math.max(0,amount)));}
        void resolve(Enemy e){if(e==activeBoss){activeBoss=null;bossBar.removeAll();}e.remove();pending.computeIfPresent(e.wave,(k,v)->v-1);}
        void update(){if(closed)return;updateVisuals();if(results){if(tick%20==0)for(UUID u:members.keySet()){Player p=Bukkit.getPlayer(u);if(p!=null)action(p,msg("results","seconds",""+Math.max(0,(end-tick+19)/20)));}if(tick>=end)restartOrClose();return;}
            if(wave==0){if(tick>=end)begin();}else{
                if(spawning>0&&tick>=nextSpawn){double h=(35+wave*15)*scale*num("difficulties."+diff+".health-factor",1);boolean boss=wave==total&&spawning==1;if(boss)h*=test?num("test.boss-health-multiplier",5):10;Enemy enemy=new Enemy(this,h,wave,boss);enemies.add(enemy);if(boss){activeBoss=enemy;for(UUID id:members.keySet()){Player p=Bukkit.getPlayer(id);if(p!=null){bossBar.addPlayer(p);p.sendTitle(color("&c&l¡JEFE DETECTADO!"),color("&e"+getConfig().getString("test.boss-name","Zombie gigante")),5,40,10);p.playSound(p.getLocation(),Sound.ENTITY_ENDER_DRAGON_GROWL,0.6f,1f);}}updateBoss();}spawning--;nextSpawn=tick+Math.max(1,cfg("spawn-interval-ticks",20));if(spawning==0&&wave<total)for(UUID u:members.keySet()){Player p=Bukkit.getPlayer(u);if(p!=null)votePrompt(p,false);}}
                {Iterator<Enemy> it=enemies.iterator();while(it.hasNext()){Enemy e=it.next();e.progress+=num("enemy-speed",2)/20.0;if(e.progress>=arena.path.size()-1){hp=Math.max(0,hp-e.hp);resolve(e);it.remove();bars();if(hp<=0){finish(false);return;}continue;}int i=(int)e.progress;double f=e.progress-i;Location l=arena.path.get(i).clone();Vector dir=arena.path.get(i+1).toVector().subtract(l.toVector());l.add(dir.clone().multiply(f));l.setDirection(dir);e.move(l);}}
                for(Tower t:towers){Enemy target=null;double best=Double.MAX_VALUE,r=num(t.key("range"),5);for(Enemy e:enemies){double d=e.display.getLocation().distanceSquared(t.loc);if(d<=r*r&&d<best){best=d;target=e;}}if(target==null)continue;if(tick%4==0)t.face(target.display.getLocation());if(tick<t.next)continue;t.next=tick+Math.max(1,cfg(t.key("interval-ticks"),20));Location center=target.display.getLocation();double area=num(t.key("area-radius"),t.type.equals("hongo")?2.5:0);List<Enemy> hits=new ArrayList<>();hits.add(target);if(area>0)for(Enemy other:enemies)if(other!=target&&other.display.getLocation().distanceSquared(center)<=area*area&&other.display.getLocation().distanceSquared(t.loc)<=r*r)hits.add(other);for(Enemy victim:hits){double hit=Math.min(victim.hp,t.attackDamage());victim.hp-=hit;t.damage+=hit;credit(t.owner,(int)Math.floor(hit*num("money-per-damage",1)));damageVisual(victim,hit);if(victim.hp<=0){t.kills++;credit(t.owner,cfg("kill-reward",10));resolve(victim);enemies.remove(victim);}else victim.refresh();}for(UUID id:members.keySet()){Player p=Bukkit.getPlayer(id);if(p!=null){Location from=t.display.getLocation(),to=center.clone().add(0,.4,0);Vector v=to.toVector().subtract(from.toVector());for(int i=1;i<=5;i++)p.spawnParticle(Particle.CRIT,from.clone().add(v.clone().multiply(i/5.0)),1,0,0,0,0);if(area>0)p.spawnParticle(Particle.CLOUD,center.clone().add(0,.2,0),6,area*.4,.1,area*.4,0);}}}
                updateBoss();for(var entry:pending.entrySet())if(entry.getValue()==0&&rewarded.add(entry.getKey())){completed++;for(UUID u:members.keySet())credit(u,75+entry.getKey()*25);}
                if(spawning==0&&enemies.isEmpty()){if(wave==total){finish(true);return;}begin();}
            }
            if(tick%20==0)for(var e:members.entrySet()){Player p=Bukkit.getPlayer(e.getKey());if(p!=null)action(p,msg("money","money",""+e.getValue(),"plants",""+towers.stream().filter(t->t.owner.equals(e.getKey())).count()));}
        }
        void updateBoss(){if(activeBoss==null)return;bossBar.setTitle(color("&c"+getConfig().getString("test.boss-name","Zombie gigante")+" &f"+(int)Math.ceil(activeBoss.hp)+"/"+(int)Math.ceil(activeBoss.max)+" HP"));bossBar.setProgress(Math.max(0,Math.min(1,activeBoss.hp/activeBoss.max)));}
        void damageVisual(Enemy e,double hit){if(effects.size()>=cfg("visuals.max-damage-labels",80))return;TextDisplay d=label(e.display.getLocation().add(0,e.height()+.65,0),"&c-"+(int)Math.ceil(hit));effects.add(new Effect(d,tick+Math.max(1,cfg("visuals.damage-label-ticks",16))));}
        void updateVisuals(){effects.removeIf(f->{if(tick<f.expires())return false;f.display().remove();return true;});for(UUID id:members.keySet()){Player p=Bukkit.getPlayer(id);if(p==null||p.getWorld()!=world)continue;if(tick%4!=0)continue;TextDisplay tag=playerTags.get(id);if(!tags.getBoolean("player.enabled",true)||tick<tagResume.getOrDefault(id,0L)){removeTag(tag);playerTags.remove(id);tag=null;}else{tagResume.remove(id);if(tag==null||!tag.isValid()||!p.equals(tag.getVehicle())){removeTag(tag);tag=mountedTag(p,"player",(float)tags.getDouble("player.passenger-height-offset",-.90),"");if(tag!=null)playerTags.put(id,tag);else playerTags.remove(id);}if(tag!=null){int slots=0;for(int i=0;i<7;i++){ItemStack item=p.getInventory().getItem(i);if(item!=null&&item.hasItemMeta()&&item.getItemMeta().getPersistentDataContainer().has(plantKey,PersistentDataType.STRING))slots++;}String text=color(formatTag("player.format","plants",""+slots,"money",""+members.get(id),"player",p.getName()));if(!text.equals(tag.getText()))tag.setText(text);}}Tower current=null;double nearest=64;Location eye=p.getEyeLocation();Vector dir=eye.getDirection();for(Tower t:towers){Vector delta=t.display.getLocation().toVector().subtract(eye.toVector());double dist=delta.lengthSquared();if(dist>nearest||dist<.01||delta.normalize().dot(dir)<.985)continue;nearest=dist;current=t;}Tower previous=looked.get(id);if(previous!=current){if(previous!=null&&!previous.tag.isDead())p.hideEntity(BloomDefense.this,previous.tag);if(current!=null&&tags.getBoolean("plant.enabled",true)){p.showEntity(BloomDefense.this,current.tag);looked.put(id,current);}else looked.remove(id);}if(current!=null&&tick%8==0)range(p,current);}}
        void range(Player p,Tower t){double r=num(t.key("range"),5);for(int i=0;i<40;i++){double a=i*Math.PI*2/40;p.spawnParticle(Particle.DUST,t.loc.clone().add(Math.cos(a)*r,.06,Math.sin(a)*r),1,0,0,0,0,new Particle.DustOptions(Color.LIME,.65f));}}
        void place(Player p,Block b,String type){UUID u=p.getUniqueId();Location l=b.getLocation().add(.5,1,.5);if(results||!arena.inside(l)||b.getY()!=Y||b.getType()!=Material.GRASS_BLOCK||towers.stream().anyMatch(t->t.loc.distanceSquared(l)<.5)||arena.path.stream().noneMatch(q->q.distanceSquared(l)<=Math.pow(num("placement-distance",5),2))){tell(p,"invalid");return;}if(towers.stream().filter(t->t.owner.equals(u)).count()>=cfg("max-plants",20)||towers.stream().filter(t->t.owner.equals(u)&&t.unit.equals(type)).count()>=cfg("plants."+baseType(type)+".limit",10)){tell(p,"limit");return;}int cost=cfg("plants."+baseType(type)+".cost",100);if(members.get(u)<cost){tell(p,"funds");return;}members.put(u,members.get(u)-cost);towers.add(new Tower(u,type,l));}
        void finish(boolean win){activeBoss=null;bossBar.removeAll();results=true;won=win;end=tick+20L*cfg("results-seconds",15);for(Enemy e:enemies)e.remove();enemies.clear();for(UUID u:members.keySet()){String k=u+".wins."+diff;if(win&&!test)data.set(k,data.getInt(k)+1);String coins=u+".seed-coins";int reward=cfg("difficulties."+diff+".seed-coins",150);if(!win)reward=(int)Math.floor(reward*.5*completed/total);if(test)reward=0;else data.set(coins,data.getInt(coins)+reward);Player p=Bukkit.getPlayer(u);if(p!=null){p.sendTitle(msg(win?"victory":"defeat"),color(test?"&7Partida de prueba": "&a+"+reward+" Seed Coins"),10,60,10);openResults(p);}}saveData();}
        void clean(){activeBoss=null;bossBar.removeAll();for(Effect f:effects)f.display().remove();effects.clear();looked.clear();for(Tower t:towers)t.remove();for(Enemy e:enemies)e.remove();towers.clear();enemies.clear();}
        void restartOrClose(){for(UUID u:new ArrayList<>(members.keySet()))if(!replay.contains(u))detach(u,true);if(members.isEmpty()){close();return;}clean();for(UUID u:members.keySet()){members.put(u,cfg("starting-money",500));Player p=Bukkit.getPlayer(u);if(p!=null){p.closeInventory();tp(p,arena.spawn());}}prepare();}
        void detach(UUID u,boolean restore){if(!members.containsKey(u))return;members.remove(u);removeTag(playerTags.remove(u));tagResume.remove(u);looked.remove(u);gamesByPlayer.remove(u);selected.remove(u);votes.remove(u);replay.remove(u);towers.removeIf(t->{if(!t.owner.equals(u))return false;t.remove();return true;});Player p=Bukkit.getPlayer(u);Snapshot s=snapshots.remove(u);if(p!=null){base.removePlayer(p);waves.removePlayer(p);bossBar.removePlayer(p);p.closeInventory();if(restore&&s!=null){s.restore(p);tp(p,lobbySpawn(s.loc()));}}}
        void leave(UUID u){detach(u,true);if(members.isEmpty())close();else if(!results&&votes.size()>=needed()&&(wave==0||spawning==0&&wave<total))begin();}
        void close(){if(closed)return;closed=true;for(UUID u:new ArrayList<>(members.keySet()))detach(u,true);clean();base.removeAll();waves.removeAll();arena.release();games.remove(this);}
    }
    private void step(){long start=System.nanoTime();tick++;if(tick%20==0){restorePlatforms();ensurePlatforms();}if(tick%4==0)updateLobbyTags();if(tick%20==0)for(Player p:Bukkit.getOnlinePlayers())if(inLobby(p))giveHotbar(p);for(Queue q:queues)q.update();for(Game g:new ArrayList<>(games))g.update();engineNanos=(engineNanos*19+System.nanoTime()-start)/20;}
    private void loadCollectionConfig(){hotbar=loadExtra("hotbar.yml");collectionMenus=loadExtra("collection-menus.yml");}
    private YamlConfiguration loadExtra(String name){File f=new File(getDataFolder(),name);if(!f.exists())saveResource(name,false);YamlConfiguration y=YamlConfiguration.loadConfiguration(f);try(var in=getResource(name)){if(in!=null)y.setDefaults(YamlConfiguration.loadConfiguration(new InputStreamReader(in,java.nio.charset.StandardCharsets.UTF_8)));}catch(IOException ex){getLogger().warning(ex.toString());}return y;}
    private String cm(String key,String fallback){return collectionMenus.getString(key,fallback);}
    private boolean inLobby(Player p){return p.getWorld()==lobbyWorld()&&!gamesByPlayer.containsKey(p.getUniqueId());}
    private List<String> plantTypes(){var sec=getConfig().getConfigurationSection("plants");return sec==null?List.of():new ArrayList<>(sec.getKeys(false));}
    private String baseType(String unit){return unit.endsWith("~shiny")?unit.substring(0,unit.length()-6):unit;}
    private boolean isShiny(String unit){return unit.endsWith("~shiny");}
    private int owned(UUID u,String unit){return data.getStringList(u+".collection").stream().filter(x->x.equals(unit)).mapToInt(x->1).sum();}
    private int collectionCount(UUID u){return data.getStringList(u+".collection").size();}
    private int capacity(UUID u){return Math.max(1,data.getInt(u+".collection-capacity",200));}
    private List<String> equipped(UUID u){return data.getStringList(u+".equipped").stream().distinct().filter(x->owned(u,x)>0&&plantTypes().contains(baseType(x))).limit(7).collect(java.util.stream.Collectors.toCollection(ArrayList::new));}
    private boolean isHotbar(ItemStack i){return i!=null&&i.hasItemMeta()&&i.getItemMeta().getPersistentDataContainer().has(hotbarKey,PersistentDataType.STRING);}
    private void giveHotbar(Player p){if(!inLobby(p))return;for(String key:List.of("plantas","equipamiento","perfil","enciclopedia")){String path="items."+key;int slot=hotbar.getInt(path+".slot",-1);if(slot<0||slot>8||!hotbar.getBoolean(path+".enabled",true))continue;ItemStack old=p.getInventory().getItem(slot);if(old!=null&&!isHotbar(old)&&!old.getType().isAir())continue;if(isHotbar(old)&&key.equals(old.getItemMeta().getPersistentDataContainer().get(hotbarKey,PersistentDataType.STRING)))continue;Material mat=Material.matchMaterial(hotbar.getString(path+".material","PAPER"));ItemStack item=lobbyItem(mat==null?Material.PAPER:mat,hotbar.getString(path+".name",key),hotbar.getStringList(path+".lore"),1);var meta=item.getItemMeta();meta.getPersistentDataContainer().set(hotbarKey,PersistentDataType.STRING,key);item.setItemMeta(meta);p.getInventory().setItem(slot,item);}}
    private void openLobbyAction(Player p,String key){if(key==null||!inLobby(p))return;switch(key){case "plantas"->openCollection(p,0,false);case "equipamiento"->openCollection(p,0,true);case "perfil"->p.performCommand("bloom perfil");case "enciclopedia"->p.sendMessage(color(cm("coming-soon","&ePróximamente en desarrollo.")));}}
    private List<String> variants(UUID u){return data.getStringList(u+".collection").stream().distinct().filter(x->plantTypes().contains(baseType(x))).sorted().toList();}
    private ItemStack collectionItem(UUID u,String unit,boolean equipped){String type=baseType(unit);Material m=Material.matchMaterial(getConfig().getString("plants."+type+".material","SUNFLOWER"));List<String> lore=new ArrayList<>();lore.add(getConfig().getString("plants."+type+".rarity","&7COMÚN"));lore.add(cm("quantity","&7Cantidad: &f{count}").replace("{count}",""+owned(u,unit)));lore.add(equipped?cm("unequip","&cClic para desequipar"):cm("equip","&aClic para equipar"));lore.add(cm("favorite","&eClic derecho: favorito"));if(data.getStringList(u+".favorites").contains(unit))lore.add("&6★");return lobbyItem(m==null?Material.SUNFLOWER:m,(isShiny(unit)?"&6SHINY ":"&a")+type,lore,Math.min(64,owned(u,unit)));}
    private void openCollection(Player p,int page,boolean equip){UUID u=p.getUniqueId();List<String> units=variants(u),eq=equipped(u);int pages=Math.max(1,(units.size()+35)/36);page=Math.max(0,Math.min(page,pages-1));Inventory inv=Bukkit.createInventory(new Menu("collection:"+page+":"+equip),54,color(cm(equip?"equipment-title":"title",equip?"&aEquipamiento":"&aPlantas")+" &7"+(equip?eq.size()+"/7":collectionCount(u)+"/"+capacity(u))));for(int i=0;i<9;i++)inv.setItem(i,lobbyItem(Material.GRAY_STAINED_GLASS_PANE," ",List.of(),1));for(int i=0;i<7;i++)inv.setItem(i+1,i<eq.size()?collectionItem(u,eq.get(i),true):lobbyItem(Material.LIGHT_GRAY_STAINED_GLASS_PANE,cm("empty-slot","&7Espacio vacío"),List.of(),1));for(int i=0;i<36&&page*36+i<units.size();i++){String unit=units.get(page*36+i);inv.setItem(9+i,collectionItem(u,unit,eq.contains(unit)));}if(page>0)inv.setItem(45,lobbyItem(Material.ARROW,cm("previous","&eAnterior"),List.of(),1));inv.setItem(49,lobbyItem(Material.BOOK,cm("switch","&aCambiar menú"),List.of(),1));if(page+1<pages)inv.setItem(53,lobbyItem(Material.ARROW,cm("next","&eSiguiente"),List.of(),1));p.openInventory(inv);}
    private boolean collectionClick(InventoryClickEvent e,Player p){if(!(e.getView().getTopInventory().getHolder() instanceof Menu m)||!m.kind.startsWith("collection:"))return false;e.setCancelled(true);if(!inLobby(p))return true;String[] parts=m.kind.split(":");int page=Integer.parseInt(parts[1]),slot=e.getRawSlot();boolean equip=Boolean.parseBoolean(parts[2]);UUID u=p.getUniqueId();List<String> eq=equipped(u),units=variants(u);if(slot==45||slot==53||slot==49){int next=slot==45?page-1:slot==53?page+1:page;Bukkit.getScheduler().runTask(this,()->openCollection(p,next,slot==49?!equip:equip));return true;}String unit=null;if(slot>=1&&slot<=7&&slot<=eq.size())unit=eq.get(slot-1);else if(slot>=9&&slot<45&&page*36+slot-9<units.size())unit=units.get(page*36+slot-9);if(unit==null)return true;if(e.isRightClick()){List<String> fav=new ArrayList<>(data.getStringList(u+".favorites"));if(!fav.remove(unit))fav.add(unit);data.set(u+".favorites",fav);}else{if(!eq.remove(unit)){if(eq.size()>=7){p.sendMessage(color(cm("full-equipment","&cMáximo 7 unidades.")));return true;}eq.add(unit);}data.set(u+".equipped",eq);}saveData();Bukkit.getScheduler().runTask(this,()->{if(inLobby(p))openCollection(p,page,equip);});return true;}
    private void grantCommand(Player p,String[] a){if(a.length<5||!a[1].equalsIgnoreCase("give")){p.sendMessage("/bloom planta give <jugador> <planta> <cantidad> [shiny]");return;}Player target=Bukkit.getPlayerExact(a[2]);String type=a[3].toLowerCase(Locale.ROOT);if(target==null||!plantTypes().contains(type)){p.sendMessage(color("&cJugador o planta no encontrados."));return;}int n;try{n=Integer.parseInt(a[4]);}catch(NumberFormatException ex){return;}UUID u=target.getUniqueId();List<String> items=new ArrayList<>(data.getStringList(u+".collection"));if(n<1||n>capacity(u)-items.size()){p.sendMessage(color("&cCantidad inválida o colección llena."));return;}String unit=type+(a.length>5&&a[5].equalsIgnoreCase("shiny")?"~shiny":"");for(int i=0;i<n;i++)items.add(unit);data.set(u+".collection",items);saveData();p.sendMessage(color("&aEntregadas "+n+" unidades de "+unit+" a "+target.getName()));}
    private record Menu(String kind) implements InventoryHolder{public Inventory getInventory(){return null;}}
    private Inventory menu(String kind,String title){return Bukkit.createInventory(new Menu(kind),27,color(title));}
    private void button(Inventory inv,int slot,Material m,String name,String... lore){ItemStack item=new ItemStack(m);var meta=item.getItemMeta();meta.setDisplayName(color(name));meta.setLore(Arrays.stream(lore).map(this::color).toList());item.setItemMeta(meta);inv.setItem(slot,item);}
    private void openResults(Player p){Inventory i=menu("results","&aResultados");button(i,11,Material.LIME_WOOL,"&aJUGAR DE NUEVO");button(i,15,Material.RED_WOOL,"&cVOLVER AL LOBBY");p.openInventory(i);}
    private void openTower(Player p,Tower t){selected.put(p.getUniqueId(),t);Game game=gamesByPlayer.get(p.getUniqueId());if(game!=null)game.range(p,t);Inventory i=menu("tower","&a"+t.type+" - Nivel "+t.level);button(i,13,Material.PAPER,"&eEstadísticas","&7Daño por ataque: "+t.attackDamage(),"&7Daño total: "+(int)t.damage,"&7Eliminados: "+t.kills,"&7Invertido: $"+t.invested);if(t.owner.equals(p.getUniqueId())){button(i,11,Material.EMERALD,"&aMejorar: $"+t.upgrade());button(i,15,Material.REDSTONE,"&cVender: $"+(int)(t.invested*num("sell-refund",.5)));}p.openInventory(i);}
    @EventHandler public void click(InventoryClickEvent e){if(!(e.getWhoClicked() instanceof Player p))return;Game g=gamesByPlayer.get(p.getUniqueId());if(g==null){if(collectionClick(e,p))return;lobbyClick(e,p);if(inLobby(p)&&(isHotbar(e.getCurrentItem())||isHotbar(e.getCursor())||e.getHotbarButton()>=0&&isHotbar(p.getInventory().getItem(e.getHotbarButton()))))e.setCancelled(true);return;}e.setCancelled(true);if(!(e.getView().getTopInventory().getHolder() instanceof Menu m)||e.getRawSlot()<0||e.getRawSlot()>=27)return;UUID u=p.getUniqueId();int slot=e.getRawSlot();if(m.kind.equals("results")&&g.results){if(slot==11){g.replay.add(u);p.closeInventory();p.sendMessage(color("&aRevancha seleccionada."));}if(slot==15)g.leave(u);return;}if(m.kind.equals("leave")){if(slot==11)g.leave(u);if(slot==15)p.closeInventory();return;}Tower t=selected.get(u);if(g.results||t==null||!g.towers.contains(t)||!t.owner.equals(u))return;if(m.kind.equals("tower")){if(slot==11&&t.level<cfg(t.key("max-level"),5)){int cost=t.upgrade();if(g.members.get(u)<cost){tell(p,"funds");return;}g.members.put(u,g.members.get(u)-cost);t.invested+=cost;t.level++;t.refresh();openTower(p,t);}if(slot==15){Inventory i=menu("sell","&cConfirmar venta");button(i,11,Material.LIME_WOOL,"&aVENDER");button(i,15,Material.RED_WOOL,"&cCANCELAR");p.openInventory(i);}}else if(m.kind.equals("sell")){if(slot==11){g.credit(u,(int)(t.invested*num("sell-refund",.5)));t.remove();g.towers.remove(t);selected.remove(u);p.closeInventory();}if(slot==15)openTower(p,t);}}
    @EventHandler public void drag(InventoryDragEvent e){if(e.getWhoClicked() instanceof Player p&&inLobby(p)&&(isHotbar(e.getOldCursor())||e.getView().getTopInventory().getHolder() instanceof Menu m0&&m0.kind.startsWith("collection:")))e.setCancelled(true);if(gamesByPlayer.containsKey(e.getWhoClicked().getUniqueId())||e.getView().getTopInventory().getHolder() instanceof Menu m&&m.kind.startsWith("queue:"))e.setCancelled(true);}
    @EventHandler public void interact(PlayerInteractEvent e){Game g=gamesByPlayer.get(e.getPlayer().getUniqueId());if(g==null){if(inLobby(e.getPlayer())&&isHotbar(e.getItem())){e.setCancelled(true);if(e.getHand()==EquipmentSlot.HAND&&e.getAction().isRightClick())openLobbyAction(e.getPlayer(),e.getItem().getItemMeta().getPersistentDataContainer().get(hotbarKey,PersistentDataType.STRING));return;}selectCorner(e);return;}e.setCancelled(true);if(e.getHand()!=EquipmentSlot.HAND||e.getClickedBlock()==null||e.getAction()!=org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK||g.results)return;Block b=e.getClickedBlock();Location l=b.getLocation().add(.5,1,.5);for(Tower t:g.towers)if(t.loc.getWorld()==l.getWorld()&&t.loc.distanceSquared(l)<.5){openTower(e.getPlayer(),t);return;}ItemStack item=e.getItem();if(item==null||!item.hasItemMeta())return;String type=item.getItemMeta().getPersistentDataContainer().get(plantKey,PersistentDataType.STRING);if(type!=null&&getConfig().isConfigurationSection("plants."+baseType(type)))g.place(e.getPlayer(),b,type);}
    @EventHandler public void move(PlayerMoveEvent e){if(e instanceof PlayerTeleportEvent)return;Game g=gamesByPlayer.get(e.getPlayer().getUniqueId());if(g!=null&&e.getTo()!=null&&!g.arena.inside(e.getTo()))e.setTo(g.arena.spawn());else if(g==null&&e.getTo()!=null)lobbyMove(e);}
    @EventHandler(priority=EventPriority.LOWEST) public void beforeTeleport(PlayerTeleportEvent e){detachTravel(e.getPlayer());}
    @EventHandler public void teleport(PlayerTeleportEvent e){if(gamesByPlayer.containsKey(e.getPlayer().getUniqueId())&&!internalTeleport.contains(e.getPlayer().getUniqueId()))e.setCancelled(true);}
    @EventHandler public void quit(PlayerQuitEvent e){UUID u=e.getPlayer().getUniqueId();removeTag(lobbyTags.remove(u));tagResume.remove(u);standing.remove(u);corners.remove(u);leaveQueue(u);Game g=gamesByPlayer.get(u);if(g!=null)g.leave(u);}
    private boolean foreign(Entity e){return e.getWorld()==world&&!(e instanceof Player)&&!e.getPersistentDataContainer().has(entityKey,PersistentDataType.BYTE);}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void preventForeignSpawn(EntitySpawnEvent e){if(foreign(e.getEntity())||lobbyMob(e.getEntity()))e.setCancelled(true);}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void preventForeignCreature(CreatureSpawnEvent e){if(foreign(e.getEntity())||lobbyMob(e.getEntity()))e.setCancelled(true);}
    @EventHandler public void loadedEntities(org.bukkit.event.world.EntitiesLoadEvent e){for(Entity entity:e.getEntities())if(foreign(entity)||lobbyMob(entity))entity.remove();}
    @EventHandler public void burn(EntityCombustEvent e){if(e.getEntity().getWorld()==world&&e.getEntity().getPersistentDataContainer().has(entityKey,PersistentDataType.BYTE))e.setCancelled(true);}
    @EventHandler public void damage(EntityDamageEvent e){if(e.getEntity().getWorld()==world||e.getEntity() instanceof Player&&e.getEntity().getWorld()==lobbyWorld())e.setCancelled(true);}
    @EventHandler public void damageBy(EntityDamageByEntityEvent e){if(e.getDamager() instanceof Player p&&gamesByPlayer.containsKey(p.getUniqueId()))e.setCancelled(true);}
    @EventHandler public void food(FoodLevelChangeEvent e){if(gamesByPlayer.containsKey(e.getEntity().getUniqueId())||e.getEntity() instanceof Player&&e.getEntity().getWorld()==lobbyWorld())e.setCancelled(true);}
    @EventHandler public void breakBlock(BlockBreakEvent e){if(e.getBlock().getWorld()==world||e.getBlock().getWorld()==lobbyWorld()&&!e.getPlayer().isOp())e.setCancelled(true);}
    @EventHandler public void placeBlock(BlockPlaceEvent e){if(e.getBlock().getWorld()==world||e.getBlock().getWorld()==lobbyWorld()&&!e.getPlayer().isOp())e.setCancelled(true);}
    @EventHandler public void drop(PlayerDropItemEvent e){if(gamesByPlayer.containsKey(e.getPlayer().getUniqueId())||isHotbar(e.getItemDrop().getItemStack()))e.setCancelled(true);}
    @EventHandler public void pickup(EntityPickupItemEvent e){if(gamesByPlayer.containsKey(e.getEntity().getUniqueId()))e.setCancelled(true);}
    @EventHandler public void swap(PlayerSwapHandItemsEvent e){if(gamesByPlayer.containsKey(e.getPlayer().getUniqueId())||isHotbar(e.getMainHandItem())||isHotbar(e.getOffHandItem()))e.setCancelled(true);}
    @EventHandler public void cmd(PlayerCommandPreprocessEvent e){if(!gamesByPlayer.containsKey(e.getPlayer().getUniqueId()))return;String root=e.getMessage().split(" ")[0].toLowerCase(Locale.ROOT);if(!Set.of("/bloom","/acceptar","/accept","/salir","/spawn","/lobby").contains(root)){e.setCancelled(true);e.getPlayer().sendMessage(color("&cUtiliza /salir para abandonar."));}}
    @Override public boolean onCommand(CommandSender s,Command command,String alias,String[] a){if(!(s instanceof Player p)){s.sendMessage("Comando para jugadores.");return true;}UUID u=p.getUniqueId();Game g=gamesByPlayer.get(u);switch(command.getName()){
        case "plantas", "equipamiento", "perfil", "enciclopedia" -> {if(inLobby(p))openLobbyAction(p,command.getName());return true;}
        case "spawn", "lobby" -> {if(g!=null){p.performCommand("salir");return true;}leaveQueue(u);tp(p,lobbySpawn(p.getLocation()));return true;}
        case "acceptar" -> {if(g!=null)g.vote(u,a.length==0?null:a[0]);else tell(p,"not-in-game");return true;}
        case "salir" -> {if(g==null){if(queued.containsKey(u)){leaveQueue(u);p.sendMessage(lm("queue-left"));}return true;}if(g.results){g.leave(u);return true;}Inventory i=menu("leave","&c¿Abandonar partida?");button(i,11,Material.RED_WOOL,"&cABANDONAR");button(i,15,Material.LIME_WOOL,"&aCANCELAR");p.openInventory(i);return true;}
    }
    if(a.length==0){p.sendMessage(color("&a/bloom jugar <solo|duo|trio|squad> <facil|normal|dificil> &7| /bloom perfil"));return true;}
    switch(a[0].toLowerCase(Locale.ROOT)){
        case "planta" -> {if(!p.isOp()){tell(p,"denied");return true;}grantCommand(p,a);}
        case "setspawn" -> {if(!p.isOp()||g!=null||p.getWorld()==world){tell(p,"denied");return true;}if(!lobbyWritable){p.sendMessage(lm("save-error"));return true;}writeLobbyLocation("spawn",p.getLocation());if(!saveLobby()){loadLobby();p.sendMessage(lm("save-error"));return true;}protectLobby();p.sendMessage(lm("spawn-saved"));}
        case "plataforma" -> {if(!p.isOp()){tell(p,"denied");return true;}platformCommand(p,a);}
        case "jugar" -> {if(g!=null||queued.containsKey(u)||a.length!=3||!DIFF.contains(a[2]))return true;int n=List.of("solo","duo","trio","squad").indexOf(a[1]);if(n>=0)queue(a[2],n+1).join(p,a[2]);}
        case "repetir" -> {if(g!=null&&g.results){g.replay.add(u);p.closeInventory();}}
        case "perfil" -> {p.sendMessage(color("&aSeed Coins: &f"+data.getInt(u+".seed-coins")));for(String d:DIFF)p.sendMessage(color("&e"+d+": &f"+data.getInt(u+".wins."+d)+" victorias"));}
        case "rendimiento" -> {if(!p.isOp()){tell(p,"denied");return true;}p.sendMessage(color("&aPartidas: &f"+games.size()+" &7| &aArenas libres: &f"+arenas.stream().filter(x->!x.busy).count()+" &7| &aMotor ms/tick: &f"+String.format(Locale.ROOT,"%.3f",engineNanos/1e6)));p.sendMessage(color("&aUnidades: &f"+games.stream().mapToInt(x->x.towers.size()).sum()+" &7| &aEnemigos: &f"+games.stream().mapToInt(x->x.enemies.size()).sum()));}
        case "reload" -> {if(!p.isOp()){tell(p,"denied");return true;}reloadConfig();loadCollectionConfig();clearLobbyTags();loadTags();loadLobby();for(Game game:games){for(TextDisplay tag:game.playerTags.values())removeTag(tag);game.playerTags.clear();for(Enemy enemy:game.enemies){removeTag(enemy.tag);enemy.tag=null;enemy.ensureTag();}for(Tower tower:game.towers){for(UUID id:game.members.keySet()){Player viewer=Bukkit.getPlayer(id);if(viewer!=null)viewer.hideEntity(this,tower.tag);}tower.refresh();}game.looked.clear();}p.sendMessage(color("&aConfiguración y nametags recargados."));}
        case "prueba" -> {if(!p.isOp()){tell(p,"denied");return true;}if(g==null){leaveQueue(u);start(List.of(p),a.length>1&&DIFF.contains(a[1])?a[1]:"facil",true);}}
        default -> p.sendMessage(color("&cSubcomando desconocido."));
    }return true;}
    @Override public List<String> onTabComplete(CommandSender s,Command c,String alias,String[] a){if(!c.getName().equals("bloom"))return List.of();List<String> opts=List.of();if(a.length==1){opts=new ArrayList<>(List.of("jugar","perfil","repetir"));if(s.isOp()){opts.add("prueba");opts.add("rendimiento");opts.add("reload");opts.add("setspawn");opts.add("plataforma");opts.add("planta");}}else if(s.isOp()&&a[0].equals("planta")){if(a.length==2)opts=List.of("give");else if(a.length==3)opts=Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();else if(a.length==4)opts=plantTypes();else if(a.length==6)opts=List.of("shiny");}else if(s.isOp()&&a.length==2&&a[0].equals("plataforma"))opts=List.of("wand","crear","eliminar","lista");else if(s.isOp()&&a.length==3&&a[0].equals("plataforma"))opts=DIFF;else if(a.length==2&&a[0].equals("jugar"))opts=List.of("solo","duo","trio","squad");else if(a.length==3&&a[0].equals("jugar")||a.length==2&&a[0].equals("prueba")&&s.isOp())opts=DIFF;String prefix=a[a.length-1].toLowerCase(Locale.ROOT);return opts.stream().filter(x->x.startsWith(prefix)).toList();}
}
