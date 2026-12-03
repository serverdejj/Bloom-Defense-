package mc.bastion.bloom;
import java.util.*;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
final class BloomPlaceholders extends PlaceholderExpansion {
    private final BloomDefense plugin;
    private volatile Map<UUID,Map<String,String>> snapshot=Map.of();
    private BloomPlaceholders(BloomDefense plugin){this.plugin=plugin;}
    static void hook(BloomDefense plugin){
        BloomPlaceholders expansion=new BloomPlaceholders(plugin);
        expansion.refresh();
        if(expansion.register()) Bukkit.getScheduler().runTaskTimer(plugin,expansion::refresh,1,10);
        else plugin.getLogger().warning("No se pudo registrar la expansion bloom.");
    }
    private void refresh(){Map<UUID,Map<String,String>> next=new HashMap<>(); for(Player p:Bukkit.getOnlinePlayers())next.put(p.getUniqueId(),plugin.tabValues(p)); snapshot=Map.copyOf(next);}
    @Override public String getIdentifier(){return "bloom";}
    @Override public String getAuthor(){return "BASTION MC";}
    @Override public String getVersion(){return plugin.getDescription().getVersion();}
    @Override public boolean persist(){return true;}
    @Override public String onRequest(OfflinePlayer player,String params){if(player==null)return "";return snapshot.getOrDefault(player.getUniqueId(),Map.of()).getOrDefault(params.toLowerCase(Locale.ROOT),"");}
}
