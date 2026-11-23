package mcjty.lostcities.network;

import io.netty.buffer.ByteBuf;
import mcjty.lostcities.LostCities;
import mcjty.lostcities.dimensions.world.WorldTypeTools;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class PacketReturnProfileToClient implements IMessage {

    private int dimension;
    private String profile;
    private boolean permanentNight;

    @Override
    public void fromBytes(ByteBuf buf) {
        dimension = buf.readInt();
        profile = NetworkTools.readString(buf);
        permanentNight = buf.isReadable() && buf.readBoolean();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(dimension);
        NetworkTools.writeString(buf, profile);
        if (permanentNight) {
            buf.writeBoolean(true);
        }
    }

    public PacketReturnProfileToClient() {
    }

    public PacketReturnProfileToClient(int dimension, String profileName, boolean permanentNight) {
        this.dimension = dimension;
        this.profile = profileName;
        this.permanentNight = permanentNight;
    }

    public static class Handler implements IMessageHandler<PacketReturnProfileToClient, IMessage> {
        @Override
        public IMessage onMessage(PacketReturnProfileToClient message, MessageContext ctx) {
            int connection = WorldTypeTools.clientConnection();
            LostCities.proxy.addScheduledTaskClient(() -> {if(LostCities.proxy.isClientConnection(ctx.netHandler))WorldTypeTools.setProfileFromServer(message.dimension, message.profile, message.permanentNight, connection);});
            return null;
        }

    }

}
