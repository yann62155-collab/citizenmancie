package fr.citizen.competences.network;

import fr.citizen.competences.Skills;
import fr.citizen.competences.client.ClientData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class Net {
    private Net() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        // optional() : les joueurs console (Geyser/ViaProxy) peuvent se connecter sans le mod.
        PayloadRegistrar r = event.registrar("1").optional();

        r.playToClient(MenuPayload.TYPE, MenuPayload.STREAM_CODEC,
                (p, ctx) -> ClientData.receive(p.json(), p.open()));

        r.playToServer(ActionPayload.TYPE, ActionPayload.STREAM_CODEC, (p, ctx) -> {
            if (!(ctx.player() instanceof ServerPlayer sp)) return;
            String a = p.action() == null ? "" : p.action();
            Component msg = null;
            if (a.startsWith("ameliorer:")) msg = Skills.ameliorer(sp, a.substring("ameliorer:".length()));
            else if (a.equals("chance")) msg = Skills.chance(sp);
            else if (a.equals("deposer")) msg = Skills.deposer(sp);
            else if (a.equals("ouvrir")) {
                open(sp);
                return;
            }
            if (msg != null) {
                sp.displayClientMessage(msg, true);
                sync(sp);
            }
        });
    }

    public static boolean hasMod(ServerPlayer player) {
        return player.connection.hasChannel(MenuPayload.TYPE);
    }

    public static void sync(ServerPlayer player) {
        if (!hasMod(player)) return;
        PacketDistributor.sendToPlayer(player, new MenuPayload(Skills.menu(player).toString(), false));
    }

    /** Ouvre le menu sur le PC du joueur. @return false si le joueur n'a pas le mod. */
    public static boolean open(ServerPlayer player) {
        if (!hasMod(player)) return false;
        PacketDistributor.sendToPlayer(player, new MenuPayload(Skills.menu(player).toString(), true));
        return true;
    }
}
