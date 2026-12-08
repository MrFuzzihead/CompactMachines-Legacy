package org.dave.CompactMachines.network;

import org.dave.CompactMachines.handler.ConfigurationHandler;
import org.dave.CompactMachines.machines.world.DimensionRegistration;
import org.dave.CompactMachines.utility.LogHelper;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public class MessageConfiguration implements IMessage, IMessageHandler<MessageConfiguration, IMessage> {

    public MessageConfiguration() {}

    @Override
    public void fromBytes(ByteBuf buf) {
        LogHelper.info("Receiving configuration from server");
        ConfigurationHandler.isServerConfig = true;
        ConfigurationHandler.dimensionId = buf.readInt();
        ConfigurationHandler.dimensionTypeId = buf.readInt();
        ConfigurationHandler.capacityRF = buf.readInt();
        ConfigurationHandler.capacityFluid = buf.readInt();
        ConfigurationHandler.capacityGas = buf.readInt();
        ConfigurationHandler.capacityMana = buf.readInt();
        ConfigurationHandler.allowRespawning = buf.readBoolean();

    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(ConfigurationHandler.dimensionId);
        buf.writeInt(ConfigurationHandler.dimensionTypeId);
        buf.writeInt(ConfigurationHandler.capacityRF);
        buf.writeInt(ConfigurationHandler.capacityFluid);
        buf.writeInt(ConfigurationHandler.capacityGas);
        buf.writeInt(ConfigurationHandler.capacityMana);
        buf.writeBoolean(ConfigurationHandler.allowRespawning);
    }

    @Override
    public IMessage onMessage(MessageConfiguration message, MessageContext ctx) {
        DimensionRegistration.ensureClientDimension(ConfigurationHandler.dimensionId);
        return null;
    }

}
