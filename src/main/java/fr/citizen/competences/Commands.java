package fr.citizen.competences;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import fr.citizen.competences.network.Net;
import fr.citizen.competences.web.WebPanel;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

public final class Commands {
    private Commands() {}

    private static final SuggestionProvider<CommandSourceStack> STATS =
            (c, b) -> SharedSuggestionProvider.suggest(Config.STATS, b);
    private static final SuggestionProvider<CommandSourceStack> MISSIONS =
            (c, b) -> SharedSuggestionProvider.suggest(Config.get().missions.stream().map(m -> m.id).toList(), b);

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(literal("competences")
                .executes(c -> ouvrir(c.getSource().getPlayerOrException()))
                .then(literal("voir").executes(c -> chat(c.getSource().getPlayerOrException())))
                .then(literal("ameliorer").then(argument("competence", StringArgumentType.word()).suggests(STATS)
                        .executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            p.sendSystemMessage(Skills.ameliorer(p, StringArgumentType.getString(c, "competence")));
                            return 1;
                        })))
                .then(literal("missions").executes(c -> missions(c.getSource().getPlayerOrException())))
                .then(literal("deposer").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    p.sendSystemMessage(Skills.deposer(p));
                    return 1;
                }))
                .then(literal("chance").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    p.sendSystemMessage(Skills.chance(p));
                    return 1;
                }))
                .then(literal("admin").requires(s -> s.hasPermission(2))
                        .then(literal("site").executes(c -> {
                            c.getSource().sendSuccess(() -> Component.literal("Site des compétences : " + WebPanel.url()
                                    + " (mot de passe dans config/citizen/competences.json)").withColor(Skills.OR), false);
                            return 1;
                        }))
                        .then(literal("recharger").executes(c -> {
                            String err = Config.load();
                            Skills.refreshAll(c.getSource().getServer());
                            WebPanel.restartIfPortChanged(c.getSource().getServer());
                            c.getSource().sendSuccess(() -> err == null
                                    ? Component.literal("Compétences rechargées.").withColor(Skills.OR)
                                    : Component.literal("Erreur : " + err).withColor(Skills.ROUGE), true);
                            return err == null ? 1 : 0;
                        }))
                        .then(literal("donner").then(argument("joueurs", GameProfileArgument.gameProfile())
                                .then(argument("points", IntegerArgumentType.integer(1))
                                        .executes(c -> donner(c, IntegerArgumentType.getInteger(c, "points"))))))
                        .then(literal("retirer").then(argument("joueurs", GameProfileArgument.gameProfile())
                                .then(argument("points", IntegerArgumentType.integer(1))
                                        .executes(c -> donner(c, -IntegerArgumentType.getInteger(c, "points"))))))
                        .then(literal("mission").then(argument("joueurs", GameProfileArgument.gameProfile())
                                .then(argument("mission", StringArgumentType.word()).suggests(MISSIONS).executes(Commands::mission))))
                        .then(literal("niveau").then(argument("joueurs", GameProfileArgument.gameProfile())
                                .then(argument("competence", StringArgumentType.word()).suggests(STATS)
                                        .then(argument("niveau", IntegerArgumentType.integer(0, 100)).executes(Commands::niveau)))))
                        .then(literal("reset").then(argument("joueurs", GameProfileArgument.gameProfile())
                                .executes(c -> reset(c, true))
                                .then(argument("rembourser", BoolArgumentType.bool())
                                        .executes(c -> reset(c, BoolArgumentType.getBool(c, "rembourser"))))))
                        .then(literal("voir").then(argument("joueurs", GameProfileArgument.gameProfile()).executes(Commands::voir)))));
    }

    // ------------------------------------------------------------------ joueur

    private static int ouvrir(ServerPlayer p) {
        if (Net.open(p)) return 1;
        if (Bedrock.isBedrock(p)) {
            menuConsole(p);
            return 1;
        }
        return chat(p);
    }

    /** Version chat (cliquable) : joueurs sans le mod. */
    private static int chat(ServerPlayer p) {
        Config.Data cfg = Config.get();
        Store.Joueur j = Store.get(p);
        p.sendSystemMessage(Component.literal("━━━ Compétences ━━━ ").withColor(Skills.OR)
                .append(Component.literal(j.points + " point(s) disponible(s)").withStyle(ChatFormatting.GREEN)));
        for (Map.Entry<String, Config.Stat> e : cfg.ameliorations.entrySet()) {
            Config.Stat s = e.getValue();
            if (!s.actif) continue;
            int lvl = Math.min(j.niveau(e.getKey()), s.niveauMax);
            MutableComponent line = Component.literal(s.nom + " " + lvl + "/" + s.niveauMax + " ").withColor(0xE8D2A0)
                    .append(Component.literal(Skills.effet(e.getKey(), Skills.bonus(j, e.getKey())) + " ").withStyle(ChatFormatting.GRAY));
            if (lvl < s.niveauMax) line.append(bouton("[Améliorer · " + s.cout(lvl) + "]", "/competences ameliorer " + e.getKey(), s.description));
            p.sendSystemMessage(line);
        }
        if (cfg.chance.actif) {
            p.sendSystemMessage(Component.literal(cfg.chance.nom + " ").withColor(0xE8D2A0)
                    .append(bouton("[Tenter · " + cfg.chance.cout + "]", "/competences chance",
                            "Une compétence au hasard parmi : " + String.join(", ", cfg.chance.parmi))));
        }
        p.sendSystemMessage(Component.literal("Parchemins de l'Académie : " + j.parchemins + " / " + ModItems.PAR_POINT + " ").withColor(0xE8D2A0)
                .append(bouton("[Déposer]", "/competences deposer", "Dépose tous tes parchemins : 100 = 1 point de compétence")));
        p.sendSystemMessage(bouton("[Voir les missions]", "/competences missions", "Missions du royaume et leurs récompenses"));
        return 1;
    }

    private static int missions(ServerPlayer p) {
        Config.Data cfg = Config.get();
        Store.Joueur j = Store.get(p);
        if (Bedrock.isBedrock(p) && !Net.hasMod(p)) {
            StringBuilder sb = new StringBuilder();
            for (Config.Mission m : cfg.missions) {
                int f = j.missionsFaites.getOrDefault(m.id, 0);
                sb.append(m.nom).append(" : +").append(m.points).append(" pts").append(f > 0 ? " (faite " + f + "x)" : "")
                        .append(m.automatique() ? "\n  " + Skills.objectif(m) + " : " + j.progression.getOrDefault("mission/" + m.id, 0) + "/" + m.quantite : "")
                        .append(m.description.isEmpty() ? "" : "\n  " + m.description).append("\n\n");
            }
            if (Bedrock.menu(p, "Missions", sb.isEmpty() ? "Aucune mission pour l'instant." : sb.toString(),
                    List.of("Mes compétences", "Fermer"), i -> { if (i == 0) ouvrir(p); })) return 1;
        }
        p.sendSystemMessage(Component.literal("━━━ Missions du royaume ━━━").withColor(Skills.OR));
        if (cfg.missions.isEmpty()) p.sendSystemMessage(Component.literal("Aucune mission pour l'instant.").withStyle(ChatFormatting.GRAY));
        for (Config.Mission m : cfg.missions) {
            int f = j.missionsFaites.getOrDefault(m.id, 0);
            String obj = m.automatique() ? "  [" + Skills.objectif(m) + " : " + j.progression.getOrDefault("mission/" + m.id, 0) + "/" + m.quantite + "]" : "";
            p.sendSystemMessage(Component.literal(m.nom + " ").withColor(0xE8D2A0)
                    .append(Component.literal("+" + m.points + " pts" + obj).withStyle(ChatFormatting.GOLD))
                    .append(Component.literal((f > 0 ? "  ✔ faite " + f + "x" : "") + (m.description.isEmpty() ? "" : " — " + m.description))
                            .withStyle(ChatFormatting.GRAY)));
        }
        p.sendSystemMessage(Component.literal("Les missions avec un objectif se valident toutes seules ; les autres sont validées par le staff.").withStyle(ChatFormatting.ITALIC, ChatFormatting.DARK_GRAY));
        return 1;
    }

    private static MutableComponent bouton(String txt, String cmd, String hover) {
        return Component.literal(txt).withStyle(s -> s.withColor(ChatFormatting.GOLD)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, cmd))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(hover))));
    }

    /** Menu à boutons natif sur Xbox / téléphone (Citizen Bedrock). */
    private static void menuConsole(ServerPlayer p) {
        Config.Data cfg = Config.get();
        Store.Joueur j = Store.get(p);
        List<String> labels = new ArrayList<>();
        List<String> actions = new ArrayList<>();
        StringBuilder txt = new StringBuilder("Points disponibles : " + j.points + "\n");
        for (Map.Entry<String, Config.Stat> e : cfg.ameliorations.entrySet()) {
            Config.Stat s = e.getValue();
            if (!s.actif) continue;
            int lvl = Math.min(j.niveau(e.getKey()), s.niveauMax);
            txt.append("\n").append(s.nom).append(" ").append(lvl).append("/").append(s.niveauMax).append(" : ")
                    .append(Skills.effet(e.getKey(), Skills.bonus(j, e.getKey())));
            if (lvl < s.niveauMax) {
                labels.add("Améliorer " + s.nom + " (" + s.cout(lvl) + " pts)");
                actions.add(e.getKey());
            }
        }
        if (cfg.chance.actif) {
            labels.add(cfg.chance.nom + " (" + cfg.chance.cout + " pts)");
            actions.add("chance");
        }
        txt.append("\n\nParchemins de l'Académie : ").append(j.parchemins).append(" / ").append(ModItems.PAR_POINT);
        labels.add("Déposer mes parchemins");
        actions.add("deposer");
        labels.add("Voir les missions");
        actions.add("missions");
        labels.add("Fermer");
        boolean sent = Bedrock.menu(p, "Compétences", txt.toString(), labels, i -> {
            if (i < 0 || i >= actions.size()) return;
            String a = actions.get(i);
            if (a.equals("missions")) {
                missions(p);
                return;
            }
            if (a.equals("deposer")) {
                p.sendSystemMessage(Skills.deposer(p));
                menuConsole(p);
                return;
            }
            p.sendSystemMessage(a.equals("chance") ? Skills.chance(p) : Skills.ameliorer(p, a));
            menuConsole(p);
        });
        if (!sent) chat(p);
    }

    // ------------------------------------------------------------------ admin

    private static Collection<com.mojang.authlib.GameProfile> profils(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        return GameProfileArgument.getGameProfiles(c, "joueurs");
    }

    private static String uuid(com.mojang.authlib.GameProfile gp) {
        Store.get(gp.getId(), gp.getName());
        return gp.getId().toString();
    }

    private static int donner(CommandContext<CommandSourceStack> c, int delta) throws CommandSyntaxException {
        int n = 0;
        for (var gp : profils(c)) if (Skills.donner(c.getSource().getServer(), uuid(gp), delta, "commande")) n++;
        int fn = n;
        c.getSource().sendSuccess(() -> Component.literal((delta > 0 ? "+" : "") + delta + " point(s) pour " + fn + " joueur(s).")
                .withColor(Skills.OR), true);
        return n;
    }

    private static int mission(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        Config.Mission m = Config.get().mission(StringArgumentType.getString(c, "mission"));
        if (m == null) {
            c.getSource().sendFailure(Component.literal("Mission inconnue (créez-la sur le site)."));
            return 0;
        }
        int n = 0;
        for (var gp : profils(c)) if (Skills.mission(c.getSource().getServer(), uuid(gp), m)) n++;
        int fn = n;
        c.getSource().sendSuccess(() -> Component.literal("Mission « " + m.nom + " » validée pour " + fn + " joueur(s) (+"
                + m.points + " pts).").withColor(Skills.OR), true);
        return n;
    }

    private static int niveau(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        String stat = StringArgumentType.getString(c, "competence");
        if (!Config.STATS.contains(stat)) {
            c.getSource().sendFailure(Component.literal("Compétences : " + String.join(", ", Config.STATS)));
            return 0;
        }
        int lvl = IntegerArgumentType.getInteger(c, "niveau");
        int n = 0;
        for (var gp : profils(c)) if (Skills.setNiveau(c.getSource().getServer(), uuid(gp), stat, lvl)) n++;
        int fn = n;
        c.getSource().sendSuccess(() -> Component.literal(stat + " fixé à " + lvl + " pour " + fn + " joueur(s).").withColor(Skills.OR), true);
        return n;
    }

    private static int reset(CommandContext<CommandSourceStack> c, boolean rembourser) throws CommandSyntaxException {
        int n = 0;
        for (var gp : profils(c)) if (Skills.reset(c.getSource().getServer(), uuid(gp), rembourser)) n++;
        int fn = n;
        c.getSource().sendSuccess(() -> Component.literal("Compétences remises à zéro pour " + fn + " joueur(s).").withColor(Skills.OR), true);
        return n;
    }

    private static int voir(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        for (var gp : profils(c)) {
            Store.Joueur j = Store.get(gp.getId(), gp.getName());
            StringBuilder sb = new StringBuilder(j.nom + " : " + j.points + " pts (total gagné " + j.totalGagne + ")");
            for (String s : Config.STATS) sb.append(" · ").append(s).append(" ").append(j.niveau(s));
            c.getSource().sendSuccess(() -> Component.literal(sb.toString()).withColor(0xE8D2A0), false);
        }
        return 1;
    }
}
