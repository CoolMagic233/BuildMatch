package me.coolmagic233.buildmatch;

import cn.nukkit.Player;
import cn.nukkit.command.CommandSender;
import cn.nukkit.level.Level;
import cn.nukkit.level.Position;
import cn.nukkit.plugin.PluginBase;
import cn.nukkit.utils.Config;
import lombok.Getter;
import me.coolmagic233.buildmatch.commands.AdminCommand;
import me.coolmagic233.buildmatch.commands.DefaultCommand;
import me.coolmagic233.buildmatch.room.RoomManager;
import me.coolmagic233.buildmatch.room.Template;
import me.coolmagic233.buildmatch.utils.PairPosition;
import me.coolmagic233.buildmatch.utils.StringGenerator;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.channels.FileChannel;
import java.util.*;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

public class BuildMatch extends PluginBase {
    @Getter
    public static BuildMatch instance;
    public static final Random RANDOM = new Random();
    public static final StringGenerator stringGenerator = new StringGenerator();
    public static final Map<String, Template> templates = new HashMap<>();
    @Getter
    public final Executor executor = Executors.newCachedThreadPool();
    @Override
    public void onEnable(){
        instance = this;
        saveDefaultConfig();

        if (getConfig().getBoolean("auto_clear")){
            File levelFiles = new File(getServer().getFilePath() + File.separator + "worlds");
            for (File file : levelFiles.listFiles()) {
                if (file.isDirectory()){
                    Level levelByName = getServer().getLevelByName(file.getName());
                    if (levelByName != null){
                        levelByName.unload();
                    }
                    if (file.getName().startsWith(getName())){
                        executor.execute(()-> deleteDir(file));
                    }
                }
            }
        }

        File templatesFolder = new File(getDataFolder() + File.separator + "templates");
        if (!templatesFolder.exists()) templatesFolder.mkdirs();

        for (File file : templatesFolder.listFiles()) {
            if (file.getName().endsWith(".yml")){
                try {
                    Config config = new Config(file, Config.YAML);
                    String level = config.getString("level");
                    File levelFiles = new File(templatesFolder, level);
                    boolean notExistLevelFiles = !levelFiles.exists();
                    if (!levelFiles.isDirectory()) notExistLevelFiles = true;
                    if (notExistLevelFiles){
                        throw new RuntimeException("The world files for "+level+" were not found");
                    }
                    int maxPlayerSize = config.getInt("maxPlayerSize");
                    int startLimitY = config.getInt("startLimitY");
                    int endLimitY = config.getInt("endLimitY");
                    Position waitPos = parsePosition(config.getString("waitPos"));
                    List<String> floorPosStringList = config.getStringList("floorPos");
                    List<String> startPosStringList = config.getStringList("startPos");
                    List<String> themes = config.getStringList("themes");
                    List<PairPosition> floorPos = floorPosStringList.stream().map(this::parsePairPosition).toList();
                    List<Position> startPos = startPosStringList.stream().map(this::parsePosition).toList();
                    templates.put(file.getName(),new Template(file.getName(),level,floorPos,startPos,themes,maxPlayerSize,waitPos,startLimitY,endLimitY));
                    getLogger().info("Room template " + file.getName() + " has loaded.");
                } catch (Exception e){
                    getLogger().error(e.getMessage(),e);
                }
            }
        }

        executor.execute(() -> {
            while (true){
                try {
                    RoomManager.updateRoom();
                    Thread.sleep(4000);
                } catch (Exception e) {
                    getLogger().error(e.getMessage(),e);
                    getServer().shutdown();
                }
            }
        });

        getServer().getCommandMap().register("",new AdminCommand());
        getServer().getCommandMap().register("",new DefaultCommand());
        getServer().getPluginManager().registerEvents(new RoomManager(),this);
        getLogger().info("BuildMatch started.");
    }

    private PairPosition parsePairPosition(String s){
        if (s.split(":").length != 2){
            throw new RuntimeException("Parsing two positions has an error in " + s);
        }
        String first = s.split(":")[0];
        String second = s.split(":")[1];
        String[] firstArray = first.split(",");
        String[] secondArray = second.split(",");
        if (firstArray.length != 3 || secondArray.length != 3){
            throw new RuntimeException("Parsing two positions has an error in " + s);
        }
        return new PairPosition(new Position(Integer.parseInt(firstArray[0]),Integer.parseInt(firstArray[1]),Integer.parseInt(firstArray[2])),new Position(Integer.parseInt(secondArray[0]),Integer.parseInt(secondArray[1]),Integer.parseInt(secondArray[2])));
    }

    private Position parsePosition(String s){
        String[] array = s.split(",");
        if (array.length != 3){
            throw new RuntimeException("Parsing a position has an error in " + s);
        }
        return new Position(Integer.parseInt(array[0]),Integer.parseInt(array[1]),Integer.parseInt(array[2]));
    }

    public static LinkedHashMap<Player, Integer> sortByValueDescending(Map<Player, Integer> map) {
        return map.entrySet()
                .stream()
                .sorted(Map.Entry.<Player, Integer>comparingByValue().reversed())
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue,
                        (oldValue, newValue) -> oldValue, // 合并函数（避免键冲突）
                        LinkedHashMap::new // 使用LinkedHashMap保持顺序
                ));
    }

    public static boolean copyFiles(File old,File target){
        int load = 1;
        File[] files = old.listFiles();
        if(files != null){
            for (File value : files) {
                load++;
                if (value.isFile()) {
                    // 复制文件
                    try {
                        File file1 = new File(target +File.separator + value.getName());
                        if(!file1.exists()){
                            try{
                                file1.createNewFile();
                            }catch (Exception e){
                                e.printStackTrace();
                            }

                        }
                        copyFile(value, file1);

                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                }
                if (value.isDirectory()) {
                    // 复制目录
                    String sourceDir = old + File.separator + value.getName();
                    String targetDir = target+ File.separator + value.getName();
                    try {
                        copyDirectiory(sourceDir, targetDir);
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                }
            }

        }
        return true;
    }

    private static void copyFile(File source,File target)
            throws IOException{

        RandomAccessFile sourceFile = new RandomAccessFile(source, "r");
        FileChannel sourceChannel = sourceFile.getChannel();

        if (!target.isFile()) {
            if (!target.createNewFile()) {
                sourceChannel.close();
                sourceFile.close();
                return;
            }
        }
        RandomAccessFile destFile = new RandomAccessFile(target, "rw");
        FileChannel destChannel = destFile.getChannel();
        long leftSize = sourceChannel.size();
        long position = 0;
        while (leftSize > 0) {
            long writeSize = sourceChannel.transferTo(position, leftSize, destChannel);
            position += writeSize;
            leftSize -= writeSize;
        }
        sourceChannel.close();
        sourceFile.close();
        destChannel.close();
        destFile.close();
    }
    /**复制文件夹   */
    private static void copyDirectiory(String sourceDir, String targetDir)
            throws IOException {
        // 新建目标目录
        File file = new File(targetDir);
        if(!file.exists()) {
            if (!file.mkdirs()) {
                getInstance().getLogger().error("新建" + targetDir + "失败");
            }
        }
        // 获取源文件夹当前下的文件或目录
        File[] files = (new File(sourceDir)).listFiles();
        if(files != null){
            for (File value : files) {
                if (value.isFile()) {
                    // 源文件
                    // 目标文件
                    File targetFile = new
                            File(new File(targetDir).getAbsolutePath()
                            + File.separator + value.getName());
                    copyFile(value, targetFile);

                }
                if (value.isDirectory()) {
                    // 准备复制的源文件夹
                    String dir1 = sourceDir + File.separator + value.getName();
                    // 准备复制的目标文件夹
                    String dir2 = targetDir + File.separator + value.getName();
                    copyDirectiory(dir1, dir2);
                }
            }
        }
    }

    public static boolean deleteDir(File dir) {
        if (dir.isDirectory()) {
            String[] children = dir.list();
            for (int i = 0; i < children.length; i++) {
                boolean success = deleteDir
                        (new File(dir, children[i]));
                if (!success) {
                    return false;
                }
            }
        }
       return dir.delete();
    }

    public static void executeCommands(String configKey, Map<String, String> placeholders, Player player){
        Config config = getInstance().getConfig();
        Object raw = config.get(configKey);
        if (!(raw instanceof List<?> list)) return;
        for (Object item : list){
            if (!(item instanceof Map<?,?> map)) continue;
            Object cmdObj = map.get("cmd");
            Object typeObj = map.get("type");
            String cmd = cmdObj != null ? cmdObj.toString() : "";
            String type = typeObj != null ? typeObj.toString() : "console";
            if (cmd.isEmpty()) continue;
            for (Map.Entry<String, String> ph : placeholders.entrySet()){
                cmd = cmd.replace(ph.getKey(), ph.getValue());
            }
            if (type.equals("player") && player != null){
                getInstance().dispatchCommand(player, cmd);
            } else {
                getInstance().dispatchCommand(getInstance().getServer().getConsoleSender(), cmd);
            }
        }
    }

    public void dispatchCommand(CommandSender commandSender, String cmd){
        getServer().dispatchCommand(commandSender, cmd);
    }

}