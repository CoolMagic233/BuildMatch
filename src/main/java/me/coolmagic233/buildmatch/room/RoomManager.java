package me.coolmagic233.buildmatch.room;

import cn.nukkit.Player;
import cn.nukkit.block.*;
import cn.nukkit.event.EventHandler;
import cn.nukkit.event.Listener;
import cn.nukkit.event.block.BlockBreakEvent;
import cn.nukkit.event.block.BlockPlaceEvent;
import cn.nukkit.event.entity.EntityDamageByEntityEvent;
import cn.nukkit.event.entity.EntityDamageEvent;
import cn.nukkit.event.inventory.InventoryTransactionEvent;
import cn.nukkit.event.player.*;
import cn.nukkit.event.server.DataPacketSendEvent;
import cn.nukkit.item.*;
import cn.nukkit.level.GameRule;
import cn.nukkit.level.Level;
import cn.nukkit.math.Vector3;
import cn.nukkit.network.protocol.CreativeContentPacket;
import cn.nukkit.network.protocol.types.inventory.creative.CreativeItemGroup;
import me.coolmagic233.buildmatch.BuildMatch;
import cn.nukkit.network.protocol.types.DisplaySlot;
import cn.nukkit.scoreboard.scoreboard.IScoreboard;
import cn.nukkit.scoreboard.scoreboard.Scoreboard;
import nissining.musicplus.player.MusicPlayer;
import oshi.driver.mac.net.NetStat;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

public class RoomManager implements Listener {
    public static final String GAME_TITLE = "建筑大师";
    public static List<GameRoom> rooms = new CopyOnWriteArrayList<>();
    public static Map<Player,Map<Integer, Item>> playerContents = new HashMap<>();
    public static int WAIT_TIME = 10;

    public static void join(Player player){
        GameRoom room = getMaxPlayersInRoom();
        if (room == null){
            player.sendMessage("很抱歉，暂时没有空余游戏房间");
            for (String quitCmd : BuildMatch.getInstance().getConfig().getStringList("quit_cmd")) {
                BuildMatch.getInstance().getServer().dispatchCommand(player,quitCmd.replace("@p",player.getName()).replace("@room",player.getLevel().getName()));
            }
            return;
        }
        if (room.getAllPlayers().contains(player)) return;
        if (room.getGameStatus() == GameStatus.WAIT){
            room.getActivePlayers().add(player);
            room.getActivePlayers().forEach(p -> p.sendMessage(p.getName() + " 加入了游戏"));
            player.teleport(room.getTemplate().getWaitPos().setLevel(room.getLevel()));
            player.setGamemode(2);
            player.removeAllEffects();
            playerContents.put(player,player.getInventory().getContents());
            MusicPlayer.players.get(player.getName()).stopMusic = true;
            Scoreboard scoreboard = new Scoreboard(player.getName(), GAME_TITLE);
            scoreboard.addViewer(player, DisplaySlot.SIDEBAR);
            room.getScoreBoards().put(player, scoreboard);
            room.getMark().put(player,0);
            player.getInventory().clearAll();
            player.getInventory().setItem(8,Item.get(ItemID.FEATHER).setCustomName("§a退出房间"));
            room.getLevel().setRaining(false);
        }
    }

    public static void quit(Player player,GameRoom room){
        if (room.getActivePlayers().contains(player) || room.getDeathPlayers().contains(player)){
            room.getActivePlayers().forEach(p -> p.sendMessage(player.getName() + " 退出了游戏"));
            room.getDeathPlayers().forEach(p -> p.sendMessage(player.getName() + " 退出了游戏"));
            player.teleport(BuildMatch.getInstance().getServer().getDefaultLevel().getSpawnLocation());
            player.setGamemode(BuildMatch.getInstance().getServer().getDefaultGamemode());
            player.getInventory().setContents(playerContents.get(player));
            playerContents.remove(player);
            player.removeAllEffects();
            room.getScoreBoards().get(player).removeViewer(player, DisplaySlot.SIDEBAR);
            room.getScoreBoards().remove(player);
            room.getActivePlayers().remove(player);
            room.getDeathPlayers().remove(player);
            MusicPlayer.players.get(player.getName()).stopMusic = true;
            for (String quitCmd : BuildMatch.getInstance().getConfig().getStringList("quit_cmd")) {
                BuildMatch.getInstance().getServer().dispatchCommand(player,quitCmd.replace("@p",player.getName()).replace("@room",room.getLevel().getName()));
            }
        }
    }

    public static void quit(Player player){
        for (GameRoom room : rooms) {
            if (room.getActivePlayers().contains(player) || room.getDeathPlayers().contains(player)){
                room.getActivePlayers().forEach(p -> p.sendMessage(player.getName() + " 退出了游戏"));
                room.getDeathPlayers().forEach(p -> p.sendMessage(player.getName() + " 退出了游戏"));
                player.teleport(BuildMatch.getInstance().getServer().getDefaultLevel().getSpawnLocation());
                player.setGamemode(BuildMatch.getInstance().getServer().getDefaultGamemode());
                player.getInventory().setContents(playerContents.get(player));
                playerContents.remove(player);
            player.removeAllEffects();
            room.getScoreBoards().get(player).removeViewer(player, DisplaySlot.SIDEBAR);
            room.getScoreBoards().remove(player);
            room.getActivePlayers().remove(player);
            room.getDeathPlayers().remove(player);
            for (String quitCmd : BuildMatch.getInstance().getConfig().getStringList("quit_cmd")) {
                    BuildMatch.getInstance().getServer().dispatchCommand(player,quitCmd.replace("@p",player.getName()).replace("@room",room.getLevel().getName()));
                }
                return;
            }
        }
    }

    public static GameRoom getMaxPlayersInRoom(){
        GameRoom gameRoom = null;
        for (GameRoom room : rooms) {
            if (room.getGameStatus() == GameStatus.WAIT){
                if (room.getAllPlayers().size() < room.getTemplate().getMaxPlayerSize()) {
                    if (gameRoom == null) {
                        gameRoom = room;
                        continue;
                    }
                    if (room.getAllPlayers().size() > gameRoom.getAllPlayers().size()) {
                        gameRoom = room;
                    }
                }
            }
        }
        return gameRoom;
    }

     public static boolean hasWaitRoom(){
        for (GameRoom room : rooms) {
            if (room.getGameStatus() == GameStatus.WAIT){
                if (room.getAllPlayers().size() < room.getTemplate().getMaxPlayerSize()) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean hasWaitRoom(String template){
        for (GameRoom room : rooms) {
            if (room.getGameStatus() == GameStatus.WAIT){
                if (room.getAllPlayers().size() < room.getTemplate().getMaxPlayerSize()) {
                    if (room.getTemplate().getName().equals(template)){
                        return true;
                    }
                }
            }
        }
        return false;
    }


    public static GameRoom getMaxPlayersInRoom(String template){
        GameRoom gameRoom = null;
        for (GameRoom room : rooms) {
            if (room.getGameStatus() == GameStatus.WAIT){
                if (room.getAllPlayers().size() < room.getTemplate().getMaxPlayerSize()) {
                    if (gameRoom == null) {
                        if (room.getTemplate().getName().equals(template)){
                            gameRoom = room;
                        }
                        continue;
                    }
                    if (room.getAllPlayers().size() > gameRoom.getAllPlayers().size()) {
                        if (room.getTemplate().getName().equals(template)){
                            gameRoom = room;
                        }
                    }
                }
            }
        }
        return gameRoom;
    }


    public static boolean inRoom(Player player,GameRoom room){
        return room.getActivePlayers().contains(player) || room.getDeathPlayers().contains(player);
    }

    public static void updateRoom(){

        for (Template template : BuildMatch.templates.values()) {
            if (!hasWaitRoom(template.getName())){
                GameRoom gameRoom = create(template);
                if (gameRoom != null){
                    gameRoom.setGameStatus(GameStatus.WAIT);
                    gameRoom.setTime(WAIT_TIME);
                    gameRoom.startGameLoop();
                    BuildMatch.getInstance().getLogger().info("创建新的游戏房间"+gameRoom.getLevelName());
                }
            }
        }
    }



    public static GameRoom create(Template template){
        GameRoom gameRoom = new GameRoom();
        gameRoom.setTemplate(template);
        String levelName = BuildMatch.getInstance().getName() + "-" +BuildMatch.stringGenerator.generate();
        BuildMatch.deleteDir(new File(BuildMatch.getInstance().getServer().getFilePath() + File.separator + "worlds",levelName));
        BuildMatch.copyFiles(new File(BuildMatch.getInstance().getDataFolder() + File.separator + "templates",template.getLevelName()),new File(BuildMatch.getInstance().getServer().getFilePath() + File.separator + "worlds",levelName));
        BuildMatch.getInstance().getServer().loadLevel(levelName);
        Level levelByName = BuildMatch.getInstance().getServer().getLevelByName(levelName);
        if (levelByName == null){
            return null;
        }
        gameRoom.setLevel(levelByName);
        gameRoom.setLevelName(levelByName.getName());
        rooms.add(gameRoom);
        return gameRoom;
    }

    @EventHandler
    public void onPacketSend(DataPacketSendEvent e){
        Player player = e.getPlayer();
        for (GameRoom room : rooms) {
            if (!inRoom(player,room)) return;
            if (e.getPacket() instanceof CreativeContentPacket packet){
                List<Item> list = packet.creativeItems.getContents().keySet().stream().toList();
                for (Item item : list) {
                    if (item.getNamespaceId().equals("minecraft:tnt")){
                        packet.creativeItems.getContents().remove(item);
                    }
                }
            }
        }
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent e){
        Player player = e.getPlayer();
        for (GameRoom room : rooms) {
            if (!inRoom(player,room)) return;
            e.setCancelled();
            if (room.getGameStatus() == GameStatus.GAME){
                if (room.isBuildTime()){
                    if (e.getItem().getBlock().getId() != Item.AIR && e.getItem().getBlock().isSolid()){
                        int minX = (int) Math.min(room.getFloorLocations().get(player).getFirst().getX(), room.getFloorLocations().get(player).getSecond().getX());
                        int minY = (int) Math.min(room.getFloorLocations().get(player).getFirst().getY(), room.getFloorLocations().get(player).getSecond().getY());
                        int minZ = (int) Math.min(room.getFloorLocations().get(player).getFirst().getZ(), room.getFloorLocations().get(player).getSecond().getZ());
                        int maxX = (int) Math.max(room.getFloorLocations().get(player).getFirst().getX(), room.getFloorLocations().get(player).getSecond().getX());
                        int maxY = (int) Math.max(room.getFloorLocations().get(player).getFirst().getY(), room.getFloorLocations().get(player).getSecond().getY());
                        int maxZ = (int) Math.max(room.getFloorLocations().get(player).getFirst().getZ(), room.getFloorLocations().get(player).getSecond().getZ());

                        for (int x = minX; x <= maxX; x++) {
                            for (int y = minY; y <= maxY; y++) {
                                for (int z = minZ; z <= maxZ; z++) {
                                    Vector3 vector3 = new Vector3(x, y, z);
                                    player.getLevel().setBlock(vector3, e.getItem().getBlock());
                                }
                            }
                        }
                    }
                }
            }
        }
    }


    @EventHandler
    public void onQuit(PlayerQuitEvent e){
        quit(e.getPlayer());
    }

    @EventHandler
    public void onMove(PlayerMoveEvent e){
        Player player = e.getPlayer();
        for (GameRoom room : rooms) {
            if (!inRoom(player,room)) return;
            if (room.getGameStatus() == GameStatus.GAME){
                if (player.getLocation().getY() > room.getTemplate().getEndLimitY()){
                    System.out.println("%s %s".formatted(player.getLocation().getY(),room.getTemplate().getEndLimitY()));
                    if (!room.isBuildTime()){
                        player.teleport(room.getFloorLocations().get(player).getFirst().setY(room.getTemplate().getEndLimitY() - 5));
                        player.sendMessage("你不能飞得太高!");
                        return;
                    }
                    player.teleport(room.getStartLocations().get(player));
                    player.sendMessage("你不能飞得太高!");
                }
                if (player.getLocation().getY() < room.getTemplate().getStartLimitY()){
                    if (!room.isBuildTime()){
                        player.teleport(room.getFloorLocations().get(player).getFirst().setY(room.getTemplate().getStartLimitY() + 5));
                        player.sendMessage("你不能飞得太低!");
                        return;
                    }
                    player.teleport(room.getStartLocations().get(player));
                    player.sendMessage("你不能飞得太低!");
                }
                if (room.isBuildTime()){
                    double minX = Math.min(room.getFloorLocations().get(player).getFirst().getX(),room.getFloorLocations().get(player).getSecond().getX());
                    double minZ = Math.min(room.getFloorLocations().get(player).getFirst().getZ(),room.getFloorLocations().get(player).getSecond().getZ());
                    double maxX = Math.max(room.getFloorLocations().get(player).getFirst().getX(),room.getFloorLocations().get(player).getSecond().getX());
                    double maxZ = Math.max(room.getFloorLocations().get(player).getFirst().getZ(),room.getFloorLocations().get(player).getSecond().getZ());

                    if (player.x < minX || player.x > maxX || player.z < minZ || player.z > maxZ){
                        player.teleport(room.getStartLocations().get(player));
                        player.sendMessage("你不能走这里!");
                    }
                }
            }
        }
    }

    @EventHandler
    public void onEntityDamageByEntity(EntityDamageByEntityEvent e){
        for (GameRoom room : rooms) {
            if (e.getDamager() instanceof Player damager) {
                if (!inRoom(damager, room)) return;
                e.setCancelled();
            }
        }
    }

    @EventHandler
    public void onSlotChange(InventoryTransactionEvent e){
        for (GameRoom room : rooms) {
            if (!inRoom(e.getTransaction().getSource(), room)) return;
            if (room.getGameStatus() != GameStatus.GAME){
                if (!room.isBuildTime()){
                    e.setCancelled();
                }
            }
        }
    }

    @EventHandler
    public void onUse(PlayerInteractEvent e){
        if (e.getAction() == PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK || e.getAction() == PlayerInteractEvent.Action.RIGHT_CLICK_AIR){
            for (GameRoom room : rooms) {
                if (!inRoom(e.getPlayer(),room)) return;
                if (room.getGameStatus() == GameStatus.WAIT){
                    if (e.getPlayer().getInventory().getItemInHand().getCustomName().equals("§a退出房间")){
                        quit(e.getPlayer());
                        return;
                    }
                }
                if (room.getGameStatus() == GameStatus.GAME){
                    if (!room.isBuildTime()){
                        Item itemInHand = e.getPlayer().getInventory().getItemInHand();
                        e.setCancelled();
                        if (itemInHand.getNamespaceId().equals("minecraft:red_terracotta")){
                            room.getMark().put(room.getCurrentMarkPlayer(),room.getMark().get(room.getCurrentMarkPlayer()) + 1);
                            room.getMarkDisplay().put(e.getPlayer(),1);
                        }
                        if (itemInHand.getNamespaceId().equals("minecraft:orange_terracotta")){
                            room.getMark().put(room.getCurrentMarkPlayer(),room.getMark().get(room.getCurrentMarkPlayer()) + 3);
                            room.getMarkDisplay().put(e.getPlayer(),3);
                        }
                        if (itemInHand.getNamespaceId().equals("minecraft:yellow_terracotta")){
                            room.getMark().put(room.getCurrentMarkPlayer(),room.getMark().get(room.getCurrentMarkPlayer()) + 5);
                            room.getMarkDisplay().put(e.getPlayer(),5);
                        }
                        if (itemInHand.getNamespaceId().equals("minecraft:lime_terracotta")){
                            room.getMark().put(room.getCurrentMarkPlayer(),room.getMark().get(room.getCurrentMarkPlayer()) + 8);
                            room.getMarkDisplay().put(e.getPlayer(),8);
                        }
                        if (itemInHand.getNamespaceId().equals("minecraft:green_terracotta")){
                            room.getMark().put(room.getCurrentMarkPlayer(),room.getMark().get(room.getCurrentMarkPlayer()) + 10);
                            room.getMarkDisplay().put(e.getPlayer(),10);
                        }
                        e.getPlayer().getInventory().clearAll();

                    }
                }
            }
        }
    }

    @EventHandler
    public void onPlace(BlockPlaceEvent e){
        for (GameRoom room : rooms) {
            if (!inRoom(e.getPlayer(),room)) return;
            if (room.getGameStatus() != GameStatus.GAME){
                e.setCancelled();
                return;
            }
            if (!room.isBuildTime()) {
                e.setCancelled();
                return;
            }
            room.getBreakBlocks().add(e.getBlock());
        }
    }

    @EventHandler
    public void onBreak(BlockBreakEvent e){
        for (GameRoom room : rooms) {
            if (!inRoom(e.getPlayer(),room)) return;
            if (!room.getBreakBlocks().contains(e.getBlock())){
                e.setCancelled();
                return;
            }
            room.getBreakBlocks().remove(e.getBlock());
        }
    }


    @EventHandler
    public void onChat(PlayerChatEvent e){
        for (GameRoom room : rooms) {
            if (!inRoom(e.getPlayer(),room)) return;
            room.sendMessageAll(e.getPlayer().getName() + "-> " + e.getMessage());
            e.setCancelled();
            if (e.getMessage().equals("set")){
                if (e.getPlayer().isOp()){
                    room.setTime(60 * 8 - 5);
                    e.getPlayer().sendMessage("Set game time done.");
                }
            }
        }
    }
}
