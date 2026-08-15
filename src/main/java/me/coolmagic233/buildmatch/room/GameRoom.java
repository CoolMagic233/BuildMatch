package me.coolmagic233.buildmatch.room;

import cn.nukkit.Player;
import cn.nukkit.block.Block;
import cn.nukkit.item.Item;
import cn.nukkit.level.Level;

import cn.nukkit.level.Position;
import cn.nukkit.level.Sound;
import lombok.Data;
import me.coolmagic233.buildmatch.BuildMatch;
import me.coolmagic233.buildmatch.utils.PairPosition;
import cn.nukkit.scoreboard.scoreboard.IScoreboard;
import nissining.musicplus.player.MusicPlayer;

import java.io.File;
import java.util.*;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CopyOnWriteArrayList;

@Data
public class GameRoom {
    private List<Player> activePlayers = new CopyOnWriteArrayList<>();
    private List<Player> deathPlayers = new CopyOnWriteArrayList<>();
    private List<Block> breakBlocks = new ArrayList<>();
    private ArrayBlockingQueue<Player> deathQueue = new ArrayBlockingQueue<>(10);
    private Level level;
    private Map<Player,Position> buildLocations = new HashMap<>();
    private Map<Player,Position> startLocations = new HashMap<>();
    private Map<Player, PairPosition> floorLocations = new HashMap<>();
    private Map<Player,IScoreboard> scoreBoards = new HashMap<>();
    private Map<Player,Integer> mark = new HashMap<>();
    private Map<Player,Integer> markDisplay = new HashMap<>();
    private GameStatus gameStatus = GameStatus.INIT;
    private boolean gameLoop = true;
    private int time;
    private int markTime;
    private final int BUILD_TIME = 60 * 8;
    private final int MARK_TIME = 20;
    private String levelName;
    private Template template;
    private Player currentMarkPlayer;
    private String theme = "建啥都行";

    public void sendMessageAll(String text){
        getActivePlayers().forEach(player -> player.sendMessage(text));
        getDeathPlayers().forEach(player -> player.sendMessage(text));
    }

    public void sendMessage(String text){
        getAllPlayers().forEach(player -> player.sendMessage(text));
    }

    public void sendActionBar(String text){
        getActivePlayers().forEach(player -> player.sendActionBar(text));
    }

    public boolean isBuildTime(){
        return time <= BUILD_TIME;
    }

    public boolean checkPlayersCount(){
        return getActivePlayers().size() >= 2;
    }

    public List<Player> getAllPlayers(){
        List<Player> list = new ArrayList<>();
        list.addAll(getActivePlayers());
        list.addAll(getDeathPlayers());
        return list;
    }

    public void startGameLoop(){
        BuildMatch.getInstance().getExecutor().execute(()->{
            while (gameLoop){
                try {
                    if (getLevel() != null) getLevel().setTime(Level.TIME_DAY);
                    for (Map.Entry<Player, IScoreboard> entry : getScoreBoards().entrySet()) {
                        Player player = entry.getKey();
                        IScoreboard scoreboard = entry.getValue();
                        List<String> lines = new ArrayList<>();
                        if (getGameStatus() == GameStatus.WAIT){
                            lines.add("等待开始...");
                        }
                        if (getGameStatus() == GameStatus.GAME){
                            if (isBuildTime()){
                                lines.add("时间: " + (BUILD_TIME - time) + "s");
                                lines.add("主题: " + getTheme());
                                lines.add("队伍: " + getAllPlayers().size());
                                lines.add("队友: " + player.getName());
                                lines.add("§7丢弃方块即可切换地板材质");
                                lines.add("模式: 单人");
                                lines.add("www.colorpixel.top");
                            }else {
                                lines.add(" ");
                                lines.add("主题: " + getTheme());
                                lines.add(" ");
                                lines.add("投票: " + getMarkDisplay().get(player));
                                lines.add(" ");
                                lines.add("模式: 单人");
                                lines.add("www.colorpixel.top");
                            }
                        }
                        scoreboard.setLines(lines);
                    }

                    if (gameStatus == GameStatus.WAIT){

                        if (!checkPlayersCount()){
                            getActivePlayers().forEach(player -> player.sendActionBar("等待游戏开始"));
                            time = 10;
                            Thread.sleep(1000);
                            continue;
                        }
                        if (time < 1){
                            setTheme(template.getThemes().get(BuildMatch.RANDOM.nextInt(template.getThemes().size()) - 1));
                            for (int i = 0; i < getAllPlayers().size(); i++) {
                                Player player = getAllPlayers().get(i);
                                Position position = template.getStartPositions().get(i);
                                player.teleport(position);
                                getBuildLocations().put(player,position);
                                getStartLocations().put(player,position);
                                getFloorLocations().put(player,template.getFloorPositions().get(i));
                                player.getInventory().clearAll();
                                player.setGamemode(1);
                                MusicPlayer.players.get(player.getName()).stopMusic = false;
                                player.sendMessage("游戏开始! 本次建筑的主题是" + getTheme());
                            }

                            setGameStatus(GameStatus.GAME);
                            Thread.sleep(1000);
                            continue;
                        }
                        sendActionBar(String.format("游戏还有%s秒开始", time));
                        getAllPlayers().forEach(p -> p.getLevel().addSound(p,Sound.RANDOM_CLICK));
                        time --;

                    }
                    if (gameStatus == GameStatus.GAME){
                        Player poll = deathQueue.poll();
                        while (poll != null){
                            for (Item item : poll.getInventory().getContents().values()) {
                                poll.getLevel().dropItem(poll.getLocation(),item);
                            }
                            poll.getInventory().clearAll();
                            poll.setGamemode(3);
                            getActivePlayers().remove(poll);
                            getDeathPlayers().add(poll);
                            sendMessageAll(poll.getName() + " 阵亡了。");
                            poll = deathQueue.poll();
                        }

                        if (!isBuildTime()){
                            if (!getBreakBlocks().isEmpty()){
                                getBreakBlocks().clear();
                            }
                            if (markTime <= 0){
                                markTime = MARK_TIME;
                                if (!getBuildLocations().isEmpty()){
                                    Player player = getBuildLocations().keySet().toArray(new Player[]{})[0];
                                    currentMarkPlayer = player;
                                    markDisplay.clear();
                                    for (Player p : getAllPlayers()) {
                                        markDisplay.put(p,0);
                                        p.teleport(getFloorLocations().get(player).getFirst().setY(template.getEndLimitY() - 5));
                                        p.getInventory().clearAll();
                                       if (!player.equals(p)){
                                           p.getInventory().setItem(0,Item.get(159,14).setCustomName("§41"));
                                           p.getInventory().setItem(1,Item.get(159,1).setCustomName("§c3"));
                                           p.getInventory().setItem(2,Item.get(159,4).setCustomName("§e5"));
                                           p.getInventory().setItem(3,Item.get(159,5).setCustomName("§68"));
                                           p.getInventory().setItem(4,Item.get(159,13).setCustomName("§a10"));
                                       }
                                    }
                                    getBuildLocations().remove(player);
                                }else {
                                    time = 5;
                                    setGameStatus(GameStatus.SETTLEMENT);
                                    LinkedHashMap<Player, Integer> playerMarkSort = BuildMatch.sortByValueDescending(getMark());
                                    int counter = 0;
                                    getAllPlayers().forEach(p -> p.sendMessage("评分结束，开始公布结果。"));
                                    for (Map.Entry<Player, Integer> entry : playerMarkSort.entrySet()) {
                                        if (counter == 0){
                                            getAllPlayers().forEach(p -> p.sendMessage("第一名: " + entry.getKey().getName() + " 分数: " + entry.getValue()));
                                        }
                                        if (counter == 1){
                                            getAllPlayers().forEach(p -> p.sendMessage("第二名: " + entry.getKey().getName() + " 分数: " + entry.getValue()));
                                        }
                                        if (counter == 2){
                                            getAllPlayers().forEach(p -> p.sendMessage("第三名: " + entry.getKey().getName() + " 分数: " + entry.getValue()));
                                        }
                                        counter ++;
                                    }
                                    getAllPlayers().forEach(p -> p.sendMessage("还有更多参与玩家获得了优异的成绩，请再接再厉。"));
                                    continue;
                                }
                            }
                            getAllPlayers().forEach(p -> p.sendActionBar(String.format("还有%ss的时间评分",markTime)));
                            markTime --;
                        }

                        if (getAllPlayers().size() <= 1 || getActivePlayers().size() == 1){
                            if (getAllPlayers().size() == 1){
                                sendMessage("恭喜"+ getActivePlayers().get(0).getName() + "夺冠!");
                            }
                            setGameStatus(GameStatus.SETTLEMENT);
                            time = 5;
                            Thread.sleep(1000);
                            continue;
                        }

                        if (getAllPlayers().isEmpty()) {
                            setGameStatus(GameStatus.INIT);
                            Thread.sleep(1000);
                            continue;
                        }

                        time ++;
                    }

                    if (gameStatus == GameStatus.SETTLEMENT){
                        sendMessageAll(String.format("正在结算，游戏结束还有%s秒",time));
                        time --;
                        if (time < 0) {
                            for (Player player : getAllPlayers()) {
                                if (player.getLevel().getName().equals(levelName)){
                                    BuildMatch.executeCommands("end_cmd",Map.of("%player%",player.getName()),player);
                                    RoomManager.quit(player,this);
                                }
                            }


                            getActivePlayers().clear();
                            getDeathPlayers().clear();

                            setGameStatus(GameStatus.INIT);
                            continue;
                        }
                    }

                    if (gameStatus == GameStatus.INIT){
                        BuildMatch.getInstance().getServer().getScheduler().scheduleDelayedTask(BuildMatch.getInstance(),()->{
                            if (BuildMatch.getInstance().getServer().isLevelLoaded(levelName)){
                                BuildMatch.getInstance().getServer().unloadLevel(this.level);
                                setLevel(null);
                            }
                        },10);
                        Thread.sleep(3000);
                        BuildMatch.deleteDir(new File("./worlds/"+levelName));
                        BuildMatch.copyFiles(new File(BuildMatch.getInstance().getDataFolder() + File.separator + "templates",template.getLevelName()),new File(BuildMatch.getInstance().getServer().getFilePath() + File.separator + "worlds",levelName));
                        BuildMatch.getInstance().getServer().loadLevel(levelName);
                        Thread.sleep(3000);
                        Level newLevel = BuildMatch.getInstance().getServer().getLevelByName(levelName);
                        if (newLevel == null) {
                            throw new RuntimeException();
                        }
                        setLevel(newLevel);
                        setTime(RoomManager.WAIT_TIME);
                        setMarkTime(0);
                        getBreakBlocks().clear();
                        getFloorLocations().clear();
                        getBuildLocations().clear();
                        getStartLocations().clear();
                        getScoreBoards().clear();
                        getMarkDisplay().clear();
                        getMark().clear();
                        setGameStatus(GameStatus.WAIT);
                        BuildMatch.getInstance().getLogger().info("还原房间"+levelName);
                    }
                    Thread.sleep(1000);
                }catch (Exception e){
                    BuildMatch.getInstance().getLogger().error("Running Error!",e);
                    getActivePlayers().forEach(p->p.kick("游戏房间运行时错误"));
                    getDeathPlayers().forEach(p->p.kick("游戏房间运行时错误"));
                    RoomManager.rooms.remove(this);
                    gameLoop = false;
                    break;
                }
            }
        });
    }

}
