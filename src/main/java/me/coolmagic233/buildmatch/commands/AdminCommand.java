package me.coolmagic233.buildmatch.commands;

import cn.nukkit.Player;
import cn.nukkit.command.Command;
import cn.nukkit.command.CommandSender;
import me.coolmagic233.buildmatch.room.GameRoom;
import me.coolmagic233.buildmatch.room.RoomManager;

import java.util.Arrays;

public class AdminCommand extends Command {
    public AdminCommand() {
        super("buildmatch-admin");
    }

    @Override
    public boolean execute(CommandSender sender, String commandLabel, String[] args) {
        if (sender.isOp()){
            if (args.length > 0){
                switch (args[0]){
                    case "list" -> {
                        sender.sendMessage("正在运行的房间有: " + String.join(",",Arrays.toString(RoomManager.rooms.stream().map(room -> room.getLevel().getName()).toList().toArray(new String[]{}))));
                    }
                    case "pass1" -> {
                        if (sender instanceof Player player){
                            for (GameRoom room : RoomManager.rooms) {
                                if (room.getAllPlayers().contains(player)){
                                    room.setTime(room.getBUILD_TIME() - 10);
                                }
                            }
                        }
                    }
                }
            }
        }
        return false;
    }
}
