package org.dave.CompactMachines.handler;

import static mcp.mobius.waila.api.SpecialChars.ITALIC;
import static mcp.mobius.waila.api.SpecialChars.RESET;
import static mcp.mobius.waila.api.SpecialChars.WHITE;
import static mcp.mobius.waila.api.SpecialChars.YELLOW;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.dave.CompactMachines.CompactMachines;
import org.dave.CompactMachines.init.ModBlocks;
import org.dave.CompactMachines.machines.MachineSaveData;
import org.dave.CompactMachines.tileentity.TileEntityInterface;
import org.dave.CompactMachines.tileentity.TileEntityMachine;
import org.dave.CompactMachines.tileentity.TileEntityRedstoneTunnel;

import mcp.mobius.waila.api.ITaggedList;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;
import mcp.mobius.waila.api.IWailaDataProvider;
import mcp.mobius.waila.api.IWailaRegistrar;

public class WailaHandler implements IWailaDataProvider {

    public static void callbackRegister(IWailaRegistrar registrar) {
        WailaHandler instance = new WailaHandler();
        registrar.registerHeadProvider(instance, ModBlocks.machine.getClass());
        registrar.registerBodyProvider(instance, ModBlocks.machine.getClass());
        registrar.registerNBTProvider(instance, ModBlocks.machine.getClass());
        // BlockInterface is the common base for interfaces, normal tunnels and redstone tunnels. Waila matches
        // providers through the block hierarchy, so registering the concrete tunnel classes as well produces
        // duplicate body/NBT sections.
        registrar.registerBodyProvider(instance, ModBlocks.interfaceblock.getClass());
        registrar.registerNBTProvider(instance, ModBlocks.interfaceblock.getClass());
    }

    @Override
    public ItemStack getWailaStack(IWailaDataAccessor accessor, IWailaConfigHandler config) {
        return null;
    }

    @Override
    public List<String> getWailaHead(ItemStack itemStack, List<String> currenttip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        TileEntity te = accessor.getTileEntity();

        if (te instanceof TileEntityMachine) {
            TileEntityMachine machine = (TileEntityMachine) te;
            if (machine.coords != -1) {
                List<String> head = new ArrayList<String>();
                head.add(
                    WHITE + StatCollector.translateToLocal(
                        "tile.compactmachines:machine.name") + RESET + YELLOW + " #" + machine.coords + RESET);
                return head;
            }
        }

        return currenttip;
    }

    @Override
    public List<String> getWailaBody(ItemStack itemStack, List<String> currenttip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        TileEntity te = accessor.getTileEntity();
        NBTTagCompound data = accessor.getNBTData();

        if (te instanceof TileEntityMachine) {
            TileEntityMachine machine = (TileEntityMachine) te;
            int room = data != null && data.hasKey("room") ? data.getInteger("room") : machine.coords;
            if (room >= 0) {
                currenttip.add(label("waila.cm.room", "#" + room));
            }

            if (machine.hasCustomName() && !machine.getCustomName()
                .equals("Compact Machine")) {
                currenttip.add(ITALIC + machine.getCustomName() + RESET);
            }

            currenttip.add(label("waila.cm.size", sizeName(machine.meta)));
            if (machine.isUpgraded) {
                currenttip.add(label("waila.cm.upgraded", "yes"));
            }

            if (data != null && data.hasKey("owner")
                && !data.getString("owner")
                    .isEmpty()) {
                currenttip.add(label("waila.cm.owner", data.getString("owner")));
            }
            if (data != null && data.getBoolean("locked")) {
                currenttip.add(label("waila.cm.locked", "yes"));
            }

            String direction = sideName(
                accessor.getSide()
                    .ordinal());
            currenttip.add(label("waila.cm.side", direction));
        } else if (te instanceof TileEntityRedstoneTunnel) {
            TileEntityRedstoneTunnel tunnel = (TileEntityRedstoneTunnel) te;
            int room = data != null && data.hasKey("room") ? data.getInteger("room") : tunnel.coords;
            int side = data != null && data.hasKey("side") ? data.getInteger("side") : tunnel.side;
            boolean output = data != null && data.hasKey("output") ? data.getBoolean("output") : tunnel.isOutput();
            if (room >= 0) {
                currenttip.add(label("waila.cm.room", "#" + room));
            }
            if (side >= 0 && side < 6) {
                currenttip.add(label("waila.cm.side", sideName(side)));
            }
            currenttip.add(label("waila.cm.mode", output ? "Output" : "Input"));
        } else if (te instanceof TileEntityInterface) {
            TileEntityInterface iface = (TileEntityInterface) te;
            int room = data != null && data.hasKey("room") ? data.getInteger("room") : iface.coords;
            int side = data != null && data.hasKey("side") ? data.getInteger("side") : iface.side;
            int mode = data != null && data.hasKey("mode") ? data.getInteger("mode") : iface._hoppingmode;
            if (room >= 0) {
                currenttip.add(label("waila.cm.room", "#" + room));
            }
            if (side >= 0 && side < 6) {
                currenttip.add(label("waila.cm.side", sideName(side)));
            }
            currenttip.add(label("waila.cm.mode", modeName(mode)));
        }

        return currenttip;
    }

    @Override
    public List<String> getWailaTail(ItemStack itemStack, List<String> currenttip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        TileEntity te = accessor.getTileEntity();
        if (te instanceof TileEntityMachine || te instanceof TileEntityInterface) {
            removeLegacyRFDisplay(currenttip);
        }
        return currenttip;
    }

    @SuppressWarnings("rawtypes")
    private static void removeLegacyRFDisplay(List<String> tooltip) {
        if (tooltip instanceof ITaggedList) {
            ((ITaggedList) tooltip).removeEntries("RFEnergyStorage");
        }
    }

    @Override
    public NBTTagCompound getNBTData(EntityPlayerMP player, TileEntity te, NBTTagCompound tag, World world, int x,
        int y, int z) {
        NBTTagCompound data = tag == null ? new NBTTagCompound() : tag;
        if (te instanceof TileEntityMachine) {
            TileEntityMachine machine = (TileEntityMachine) te;
            data.setInteger("room", machine.coords);
            data.setInteger("size", machine.meta);
            data.setBoolean("upgraded", machine.isUpgraded);
            MachineSaveData saveData = CompactMachines.instance == null ? null
                : CompactMachines.instance.machineHandler;
            if (saveData != null && machine.coords >= 0) {
                String owner = saveData.getRoomOwnerName(machine.coords);
                if (owner != null) {
                    data.setString("owner", owner);
                }
                data.setBoolean("locked", saveData.isLocked(machine.coords));
            }
        } else if (te instanceof TileEntityRedstoneTunnel) {
            TileEntityRedstoneTunnel tunnel = (TileEntityRedstoneTunnel) te;
            data.setInteger("room", tunnel.coords);
            data.setInteger("side", tunnel.side);
            data.setBoolean("output", tunnel.isOutput());
        } else if (te instanceof TileEntityInterface) {
            TileEntityInterface iface = (TileEntityInterface) te;
            data.setInteger("room", iface.coords);
            data.setInteger("side", iface.side);
            data.setInteger("mode", iface.getHoppingMode(ForgeDirection.UNKNOWN));
        }
        return data;
    }

    private static String label(String key, String value) {
        return YELLOW + StatCollector.translateToLocal(key) + ": " + RESET + value;
    }

    private static String sideName(int side) {
        String direction = ForgeDirection.getOrientation(side)
            .toString();
        return direction.substring(0, 1) + direction.substring(1)
            .toLowerCase();
    }

    private static String sizeName(int meta) {
        String key;
        switch (meta) {
            case 0:
                key = "tooltip.cm:machine.size.zero";
                break;
            case 1:
                key = "tooltip.cm:machine.size.one";
                break;
            case 2:
                key = "tooltip.cm:machine.size.two";
                break;
            case 3:
                key = "tooltip.cm:machine.size.three";
                break;
            case 4:
                key = "tooltip.cm:machine.size.four";
                break;
            case 5:
                key = "tooltip.cm:machine.size.five";
                break;
            default:
                key = "tooltip.cm:machine.size.zero";
                break;
        }
        return StatCollector.translateToLocal(key);
    }

    private static String modeName(int mode) {
        String name;
        switch (mode) {
            case 1:
                name = "importing";
                break;
            case 2:
                name = "exporting";
                break;
            case 3:
                name = "auto";
                break;
            case 4:
                name = "both";
                break;
            default:
                name = "disabled";
                break;
        }
        return StatCollector.translateToLocal("container.cm:hoppingMode." + name);
    }
}
