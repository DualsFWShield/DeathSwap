package be.dualsfwshield.deathswap.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.GameRule;
import org.bukkit.Keyed;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.attribute.Attribute;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.potion.PotionEffectType;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Lightweight compatibility bridge for Paper 1.18.2 through 26.4.1+ (Java 17+).
 * <p>
 * All reflective handles are resolved once at class initialization so runtime
 * overhead is negligible. Avoids direct bytecode coupling to types that changed
 * between enum/class and interface across Minecraft versions (e.g.
 * {@code InventoryView}, {@code Sound}, {@code Attribute}, {@code GameRule}).
 */
public final class Compat {

    private static final LegacyComponentSerializer LEGACY_SECTION = LegacyComponentSerializer.legacySection();
    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();

    // ── InventoryView reflection (class <=1.20.6, interface >=1.21) ─────
    private static final Method INV_EVENT_GET_VIEW;
    private static final Method VIEW_TITLE_COMPONENT;
    private static final Method VIEW_GET_TITLE_STRING;
    private static final Method VIEW_GET_TOP_INVENTORY;

    // ── GameRule reflection (camelCase <=1.21.10, Registry snake_case >=1.21.11) ──
    private static final Registry<?> GAME_RULE_REGISTRY;
    private static final Method GAME_RULE_GET_KEY;
    private static final Method GAME_RULE_GET_NAME;
    private static final Method GAME_RULE_VALUES;
    private static final Method GAME_RULE_GET_BY_NAME;
    private static final Method WORLD_SET_KEEP_SPAWN_IN_MEMORY;

    // ── Registries & renamed constants ──────────────────────────────────
    private static final Registry<?> EFFECT_REGISTRY;
    private static final Method POTION_GET_BY_NAME;
    private static final Attribute MAX_HEALTH_ATTRIBUTE;
    private static final PotionEffectType RESISTANCE_EFFECT;
    private static final Enchantment UNBREAKING_ENCHANTMENT;

    // ── Sound reflection (enum <=1.21.2, interface >=1.21.3) ────────────
    private static final Class<?> SOUND_CLASS;

    // ── Player respawn location (BedSpawn <=1.20.2, Respawn >=1.20.4) ───
    private static final Method PLAYER_GET_RESPAWN;
    private static final Method PLAYER_SET_RESPAWN;
    private static final Method PLAYER_GET_BED_SPAWN;
    private static final Method PLAYER_SET_BED_SPAWN;

    // ── WorldCreator.ofKey / Bukkit.getWorld(NamespacedKey) ─────────────
    private static final Method WORLD_CREATOR_OF_KEY;
    private static final Method BUKKIT_GET_WORLD_BY_KEY;

    // ── Alias maps ──────────────────────────────────────────────────────
    private static final Map<String, String> SNAKE_TO_CAMEL = new HashMap<>();
    private static final Map<String, String> CAMEL_TO_SNAKE = new HashMap<>();
    private static final Map<String, String> POTION_ALIASES = new HashMap<>();
    private static final Map<String, String> SOUND_KEY_FALLBACKS = new HashMap<>();

    static {
        // Bidirectional gamerule aliases (26.x / 1.21.11+ snake_case <-> <=1.21.10 camelCase)
        registerGameRuleAlias("advance_time", "doDaylightCycle");
        registerGameRuleAlias("advance_weather", "doWeatherCycle");
        registerGameRuleAlias("natural_health_regeneration", "naturalRegeneration");
        registerGameRuleAlias("show_advancement_messages", "announceAdvancements");
        registerGameRuleAlias("immediate_respawn", "doImmediateRespawn");
        registerGameRuleAlias("respawn_radius", "spawnRadius");
        registerGameRuleAlias("spawn_mobs", "doMobSpawning");
        registerGameRuleAlias("spawn_phantoms", "doInsomnia");
        registerGameRuleAlias("spawn_wandering_traders", "doTraderSpawning");
        registerGameRuleAlias("spawn_wardens", "doWardenSpawning");
        registerGameRuleAlias("entity_drops", "doEntityDrops");
        registerGameRuleAlias("mob_drops", "doMobLoot");
        registerGameRuleAlias("block_drops", "doTileDrops");
        registerGameRuleAlias("fire_spread_radius_around_player", "doFireTick");
        registerGameRuleAlias("keep_inventory", "keepInventory");
        registerGameRuleAlias("mob_griefing", "mobGriefing");
        registerGameRuleAlias("show_death_messages", "showDeathMessages");
        registerGameRuleAlias("random_tick_speed", "randomTickSpeed");
        registerGameRuleAlias("send_command_feedback", "sendCommandFeedback");
        registerGameRuleAlias("log_admin_commands", "logAdminCommands");
        registerGameRuleAlias("reduced_debug_info", "reducedDebugInfo");
        registerGameRuleAlias("drowning_damage", "drowningDamage");
        registerGameRuleAlias("fall_damage", "fallDamage");
        registerGameRuleAlias("fire_damage", "fireDamage");
        registerGameRuleAlias("freeze_damage", "freezeDamage");
        registerGameRuleAlias("max_entity_cramming", "maxEntityCramming");
        registerGameRuleAlias("spawn_chunk_radius", "spawnChunkRadius");
        registerGameRuleAlias("locator_bar", "locatorBar");
        registerGameRuleAlias("allow_entering_nether_using_portals", "allowEnteringNetherUsingPortals");

        // Bidirectional potion aliases (1.20.5+ <-> <=1.20.4)
        registerPotionAlias("RESISTANCE", "DAMAGE_RESISTANCE");
        registerPotionAlias("STRENGTH", "INCREASE_DAMAGE");
        registerPotionAlias("HASTE", "FASTER_DIGGING");
        registerPotionAlias("SLOWNESS", "SLOW");
        registerPotionAlias("NAUSEA", "CONFUSION");
        registerPotionAlias("JUMP_BOOST", "JUMP");
        registerPotionAlias("INSTANT_HEALTH", "HEAL");
        registerPotionAlias("INSTANT_DAMAGE", "HARM");

        // Multi-word sound fallbacks when Sound field reflection is unavailable
        SOUND_KEY_FALLBACKS.put("BLOCK_NOTE_BLOCK_HAT", "block.note_block.hat");
        SOUND_KEY_FALLBACKS.put("BLOCK_NOTE_BLOCK_PLING", "block.note_block.pling");
        SOUND_KEY_FALLBACKS.put("BLOCK_NOTE_BLOCK_BASS", "block.note_block.bass");
        SOUND_KEY_FALLBACKS.put("BLOCK_NOTE_BLOCK_CHIME", "block.note_block.chime");
        SOUND_KEY_FALLBACKS.put("BLOCK_ANVIL_USE", "block.anvil.use");
        SOUND_KEY_FALLBACKS.put("BLOCK_WOOD_BREAK", "block.wood.break");
        SOUND_KEY_FALLBACKS.put("ENTITY_ENDERMAN_TELEPORT", "entity.enderman.teleport");
        SOUND_KEY_FALLBACKS.put("ENTITY_ENDER_DRAGON_GROWL", "entity.ender_dragon.growl");
        SOUND_KEY_FALLBACKS.put("ENTITY_EXPERIENCE_ORB_PICKUP", "entity.experience_orb.pickup");
        SOUND_KEY_FALLBACKS.put("ENTITY_GENERIC_EXPLODE", "entity.generic.explode");
        SOUND_KEY_FALLBACKS.put("ENTITY_PLAYER_LEVELUP", "entity.player.levelup");
        SOUND_KEY_FALLBACKS.put("ENTITY_VILLAGER_NO", "entity.villager.no");
        SOUND_KEY_FALLBACKS.put("ENTITY_WITHER_DEATH", "entity.wither.death");
        SOUND_KEY_FALLBACKS.put("ITEM_BOOK_PAGE_TURN", "item.book.page_turn");
        SOUND_KEY_FALLBACKS.put("UI_BUTTON_CLICK", "ui.button.click");
        SOUND_KEY_FALLBACKS.put("UI_TOAST_CHALLENGE_COMPLETE", "ui.toast.challenge_complete");

        // InventoryView handles (never directly referenced in bytecode)
        INV_EVENT_GET_VIEW = findMethod(InventoryEvent.class, "getView");
        Class<?> viewClass = findClass("org.bukkit.inventory.InventoryView");
        VIEW_TITLE_COMPONENT = viewClass != null ? findMethod(viewClass, "title") : null;
        VIEW_GET_TITLE_STRING = viewClass != null ? findMethod(viewClass, "getTitle") : null;
        VIEW_GET_TOP_INVENTORY = viewClass != null ? findMethod(viewClass, "getTopInventory") : null;

        // GameRule handles
        GAME_RULE_REGISTRY = findRegistryField("GAME_RULE");
        GAME_RULE_GET_KEY = findMethod(GameRule.class, "getKey");
        GAME_RULE_GET_NAME = findMethod(GameRule.class, "getName");
        GAME_RULE_VALUES = findMethod(GameRule.class, "values");
        GAME_RULE_GET_BY_NAME = findMethod(GameRule.class, "getByName", String.class);
        WORLD_SET_KEEP_SPAWN_IN_MEMORY = findMethod(World.class, "setKeepSpawnInMemory", boolean.class);

        // Effect registry & legacy getByName
        EFFECT_REGISTRY = findRegistryField("EFFECT");
        POTION_GET_BY_NAME = findMethod(PotionEffectType.class, "getByName", String.class);

        // Sound class (never directly referenced in bytecode)
        SOUND_CLASS = findClass("org.bukkit.Sound");

        // Player respawn location handles
        PLAYER_GET_RESPAWN = findMethod(Player.class, "getRespawnLocation");
        PLAYER_SET_RESPAWN = findMethod(Player.class, "setRespawnLocation", Location.class, boolean.class);
        PLAYER_GET_BED_SPAWN = findMethod(Player.class, "getBedSpawnLocation");
        PLAYER_SET_BED_SPAWN = findMethod(Player.class, "setBedSpawnLocation", Location.class, boolean.class);

        // WorldCreator.ofKey & Bukkit.getWorld(NamespacedKey)
        WORLD_CREATOR_OF_KEY = findMethod(WorldCreator.class, "ofKey", NamespacedKey.class);
        BUKKIT_GET_WORLD_BY_KEY = findMethod(Bukkit.class, "getWorld", NamespacedKey.class);

        // Cached lookups
        MAX_HEALTH_ATTRIBUTE = resolveMaxHealthAttribute();
        RESISTANCE_EFFECT = resolvePotionEffect("resistance");
        UNBREAKING_ENCHANTMENT = resolveUnbreakingEnchantment();
    }

    private Compat() {
    }

    private static void registerGameRuleAlias(String snake, String camel) {
        SNAKE_TO_CAMEL.put(snake, camel);
        CAMEL_TO_SNAKE.put(camel, snake);
    }

    private static void registerPotionAlias(String modern, String legacy) {
        POTION_ALIASES.put(modern, legacy);
        POTION_ALIASES.put(legacy, modern);
    }

    private static Class<?> findClass(String name) {
        try {
            return Class.forName(name);
        } catch (Throwable t) {
            return null;
        }
    }

    private static Method findMethod(Class<?> owner, String name, Class<?>... params) {
        if (owner == null) {
            return null;
        }
        try {
            return owner.getMethod(name, params);
        } catch (Throwable t) {
            return null;
        }
    }

    private static Registry<?> findRegistryField(String fieldName) {
        try {
            Field field = Registry.class.getField(fieldName);
            Object val = field.get(null);
            return val instanceof Registry<?> reg ? reg : null;
        } catch (Throwable t) {
            return null;
        }
    }

    // ── InventoryView ───────────────────────────────────────────────────

    public static Component getViewTitle(InventoryEvent event) {
        if (event == null || INV_EVENT_GET_VIEW == null) {
            return Component.empty();
        }
        try {
            Object view = INV_EVENT_GET_VIEW.invoke(event);
            if (view == null) {
                return Component.empty();
            }
            if (VIEW_TITLE_COMPONENT != null) {
                Object title = VIEW_TITLE_COMPONENT.invoke(view);
                if (title instanceof Component comp) {
                    return comp;
                }
            }
            if (VIEW_GET_TITLE_STRING != null) {
                Object title = VIEW_GET_TITLE_STRING.invoke(view);
                if (title instanceof String str) {
                    return LEGACY_SECTION.deserialize(str);
                }
            }
        } catch (Throwable ignored) {
        }
        return Component.empty();
    }

    public static String getViewTitleLegacy(InventoryEvent event) {
        if (event == null || INV_EVENT_GET_VIEW == null) {
            return "";
        }
        try {
            Object view = INV_EVENT_GET_VIEW.invoke(event);
            if (view == null) {
                return "";
            }
            if (VIEW_GET_TITLE_STRING != null) {
                Object title = VIEW_GET_TITLE_STRING.invoke(view);
                if (title instanceof String str) {
                    return str;
                }
            }
            if (VIEW_TITLE_COMPONENT != null) {
                Object title = VIEW_TITLE_COMPONENT.invoke(view);
                if (title instanceof Component comp) {
                    return LEGACY_SECTION.serialize(comp);
                }
            }
        } catch (Throwable ignored) {
        }
        return "";
    }

    public static String getViewTitlePlain(InventoryEvent event) {
        return PLAIN.serialize(getViewTitle(event));
    }

    public static Inventory getTopInventory(InventoryEvent event) {
        if (event == null) {
            return null;
        }
        if (INV_EVENT_GET_VIEW != null && VIEW_GET_TOP_INVENTORY != null) {
            try {
                Object view = INV_EVENT_GET_VIEW.invoke(event);
                if (view != null) {
                    Object inv = VIEW_GET_TOP_INVENTORY.invoke(view);
                    if (inv instanceof Inventory inventory) {
                        return inventory;
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        return event.getInventory();
    }

    // ── GameRules ───────────────────────────────────────────────────────

    public static List<GameRule<?>> getAllGameRules() {
        List<GameRule<?>> result = new ArrayList<>();
        if (GAME_RULE_REGISTRY != null) {
            for (Object obj : GAME_RULE_REGISTRY) {
                if (obj instanceof GameRule<?> rule) {
                    result.add(rule);
                }
            }
            return result;
        }
        if (GAME_RULE_VALUES != null) {
            try {
                Object values = GAME_RULE_VALUES.invoke(null);
                if (values instanceof GameRule<?>[] arr) {
                    Collections.addAll(result, arr);
                }
            } catch (Throwable ignored) {
            }
        }
        return result;
    }

    public static String getGameRuleName(GameRule<?> rule) {
        if (rule == null) {
            return "";
        }
        if (GAME_RULE_GET_KEY != null) {
            try {
                Object key = GAME_RULE_GET_KEY.invoke(rule);
                if (key instanceof NamespacedKey nsKey) {
                    return nsKey.getKey();
                }
            } catch (Throwable ignored) {
            }
        }
        if (GAME_RULE_GET_NAME != null) {
            try {
                Object name = GAME_RULE_GET_NAME.invoke(rule);
                if (name instanceof String str) {
                    return str;
                }
            } catch (Throwable ignored) {
            }
        }
        return rule.toString();
    }

    public static GameRule<?> resolveGameRule(String ruleName) {
        if (ruleName == null || ruleName.isBlank()) {
            return null;
        }
        String raw = ruleName.trim();
        if (raw.startsWith("minecraft:")) {
            raw = raw.substring("minecraft:".length());
        }

        if (GAME_RULE_REGISTRY != null) {
            // Try exact key, mapped camel->snake, generic camel->snake
            GameRule<?> found = getGameRuleFromRegistry(raw);
            if (found != null) {
                return found;
            }
            String mapped = CAMEL_TO_SNAKE.get(raw);
            if (mapped != null) {
                found = getGameRuleFromRegistry(mapped);
                if (found != null) {
                    return found;
                }
            }
            String converted = camelToSnake(raw);
            if (!converted.equals(raw)) {
                found = getGameRuleFromRegistry(converted);
                if (found != null) {
                    return found;
                }
            }
            return null;
        }

        // Legacy GameRule.getByName (<=1.21.10, camelCase)
        if (GAME_RULE_GET_BY_NAME != null) {
            GameRule<?> found = getGameRuleByName(raw);
            if (found != null) {
                return found;
            }
            String mapped = SNAKE_TO_CAMEL.get(raw.toLowerCase(Locale.ROOT));
            if (mapped != null) {
                found = getGameRuleByName(mapped);
                if (found != null) {
                    return found;
                }
            }
            String converted = snakeToCamel(raw.toLowerCase(Locale.ROOT));
            if (!converted.equals(raw)) {
                found = getGameRuleByName(converted);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static GameRule<?> getGameRuleFromRegistry(String key) {
        if (GAME_RULE_REGISTRY == null || key == null) {
            return null;
        }
        try {
            NamespacedKey nsKey = key.contains(":")
                    ? NamespacedKey.fromString(key.toLowerCase(Locale.ROOT))
                    : NamespacedKey.minecraft(key.toLowerCase(Locale.ROOT));
            if (nsKey == null) {
                return null;
            }
            Object val = GAME_RULE_REGISTRY.get(nsKey);
            return val instanceof GameRule<?> rule ? rule : null;
        } catch (Throwable t) {
            return null;
        }
    }

    private static GameRule<?> getGameRuleByName(String name) {
        if (GAME_RULE_GET_BY_NAME == null || name == null) {
            return null;
        }
        try {
            Object val = GAME_RULE_GET_BY_NAME.invoke(null, name);
            return val instanceof GameRule<?> rule ? rule : null;
        } catch (Throwable t) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    public static boolean setGameRule(World world, String ruleName, String value) {
        if (world == null || ruleName == null || value == null) {
            return false;
        }
        GameRule<?> rule = resolveGameRule(ruleName);
        if (rule == null) {
            return false;
        }
        if (rule.getType() == Boolean.class) {
            world.setGameRule((GameRule<Boolean>) rule, Boolean.parseBoolean(value));
            return true;
        }
        if (rule.getType() == Integer.class) {
            world.setGameRule((GameRule<Integer>) rule, Integer.parseInt(value));
            return true;
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    public static boolean setBooleanGameRule(World world, String ruleName, boolean value) {
        if (world == null) {
            return false;
        }
        GameRule<?> rule = resolveGameRule(ruleName);
        if (rule != null && rule.getType() == Boolean.class) {
            world.setGameRule((GameRule<Boolean>) rule, value);
            return true;
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    public static boolean setIntGameRule(World world, String ruleName, int value) {
        if (world == null) {
            return false;
        }
        GameRule<?> rule = resolveGameRule(ruleName);
        if (rule != null && rule.getType() == Integer.class) {
            world.setGameRule((GameRule<Integer>) rule, value);
            return true;
        }
        return false;
    }

    public static void disableSpawnChunks(World world) {
        if (world == null) {
            return;
        }
        if (setIntGameRule(world, "spawn_chunk_radius", 0)) {
            return;
        }
        if (WORLD_SET_KEEP_SPAWN_IN_MEMORY != null) {
            try {
                WORLD_SET_KEEP_SPAWN_IN_MEMORY.invoke(world, false);
            } catch (Throwable ignored) {
            }
        }
    }

    public static String getGameruleConfigValue(Map<String, String> gamerules, String serverRuleName,
            String defaultValue) {
        if (gamerules == null || serverRuleName == null) {
            return defaultValue;
        }
        String key = findExistingGameruleKey(gamerules, serverRuleName);
        return key != null ? gamerules.get(key) : defaultValue;
    }

    public static void setGameruleConfigValue(Map<String, String> gamerules, String serverRuleName, String value) {
        if (gamerules == null || serverRuleName == null) {
            return;
        }
        String existingKey = findExistingGameruleKey(gamerules, serverRuleName);
        gamerules.put(existingKey != null ? existingKey : serverRuleName, value);
    }

    private static String findExistingGameruleKey(Map<String, String> gamerules, String ruleName) {
        if (gamerules.containsKey(ruleName)) {
            return ruleName;
        }
        String snake = CAMEL_TO_SNAKE.get(ruleName);
        if (snake != null && gamerules.containsKey(snake)) {
            return snake;
        }
        String camel = SNAKE_TO_CAMEL.get(ruleName);
        if (camel != null && gamerules.containsKey(camel)) {
            return camel;
        }
        String genericSnake = camelToSnake(ruleName);
        if (gamerules.containsKey(genericSnake)) {
            return genericSnake;
        }
        String genericCamel = snakeToCamel(ruleName);
        if (gamerules.containsKey(genericCamel)) {
            return genericCamel;
        }
        return null;
    }

    public static String camelToSnake(String input) {
        return input.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase(Locale.ROOT);
    }

    public static String snakeToCamel(String input) {
        StringBuilder sb = new StringBuilder(input.length());
        boolean upperNext = false;
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c == '_') {
                upperNext = true;
            } else if (upperNext) {
                sb.append(Character.toUpperCase(c));
                upperNext = false;
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    // ── Attributes ──────────────────────────────────────────────────────

    public static Attribute getMaxHealthAttribute() {
        return MAX_HEALTH_ATTRIBUTE;
    }

    private static Attribute resolveMaxHealthAttribute() {
        for (String key : new String[] { "max_health", "generic.max_health" }) {
            try {
                Attribute attr = Registry.ATTRIBUTE.get(NamespacedKey.minecraft(key));
                if (attr != null) {
                    return attr;
                }
            } catch (Throwable ignored) {
            }
        }
        for (String fieldName : new String[] { "MAX_HEALTH", "GENERIC_MAX_HEALTH" }) {
            try {
                Object val = Attribute.class.getField(fieldName).get(null);
                if (val instanceof Attribute attr) {
                    return attr;
                }
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    // ── PotionEffectType ────────────────────────────────────────────────

    public static PotionEffectType getResistanceEffect() {
        return RESISTANCE_EFFECT;
    }

    public static PotionEffectType resolvePotionEffect(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        String trimmed = name.trim();
        String upper = trimmed.toUpperCase(Locale.ROOT);
        PotionEffectType found = lookupPotionSingle(trimmed, upper);
        if (found != null) {
            return found;
        }
        String alias = POTION_ALIASES.get(upper);
        if (alias != null) {
            return lookupPotionSingle(alias, alias);
        }
        return null;
    }

    private static PotionEffectType lookupPotionSingle(String raw, String upper) {
        String key = raw.toLowerCase(Locale.ROOT);
        if (key.startsWith("minecraft:")) {
            key = key.substring("minecraft:".length());
        }
        if (EFFECT_REGISTRY != null) {
            try {
                NamespacedKey nsKey = NamespacedKey.minecraft(key);
                Object val = EFFECT_REGISTRY.get(nsKey);
                if (val instanceof PotionEffectType type) {
                    return type;
                }
            } catch (Throwable ignored) {
            }
        }
        try {
            PotionEffectType type = PotionEffectType.getByKey(NamespacedKey.minecraft(key));
            if (type != null) {
                return type;
            }
        } catch (Throwable ignored) {
        }
        if (POTION_GET_BY_NAME != null) {
            try {
                Object val = POTION_GET_BY_NAME.invoke(null, upper);
                if (val instanceof PotionEffectType type) {
                    return type;
                }
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    // ── Enchantments ────────────────────────────────────────────────────

    public static Enchantment getUnbreakingEnchantment() {
        return UNBREAKING_ENCHANTMENT;
    }

    private static Enchantment resolveUnbreakingEnchantment() {
        try {
            Enchantment ench = Registry.ENCHANTMENT.get(NamespacedKey.minecraft("unbreaking"));
            if (ench != null) {
                return ench;
            }
        } catch (Throwable ignored) {
        }
        for (String fieldName : new String[] { "UNBREAKING", "DURABILITY" }) {
            try {
                Object val = Enchantment.class.getField(fieldName).get(null);
                if (val instanceof Enchantment ench) {
                    return ench;
                }
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    // ── Sounds (zero Sound enum/interface coupling) ─────────────────────

    public static String normalizeSoundKey(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        String trimmed = raw.trim();
        if (trimmed.contains(".")) {
            String lower = trimmed.toLowerCase(Locale.ROOT);
            return lower.startsWith("minecraft:") ? lower.substring("minecraft:".length()) : lower;
        }

        String upper = trimmed.toUpperCase(Locale.ROOT);
        if (SOUND_CLASS != null) {
            try {
                Object soundObj = SOUND_CLASS.getField(upper).get(null);
                if (soundObj instanceof Keyed keyed) {
                    return keyed.getKey().getKey();
                }
            } catch (Throwable ignored) {
            }
        }

        String fallback = SOUND_KEY_FALLBACKS.get(upper);
        if (fallback != null) {
            return fallback;
        }
        return trimmed.toLowerCase(Locale.ROOT).replace('_', '.');
    }

    public static void playSound(Player player, String keyOrLegacy, float volume, float pitch) {
        if (player == null || keyOrLegacy == null || keyOrLegacy.isBlank()) {
            return;
        }
        String key = normalizeSoundKey(keyOrLegacy);
        if (!key.isEmpty()) {
            player.playSound(player.getLocation(), "minecraft:" + key, volume, pitch);
        }
    }

    // ── Player respawn location ─────────────────────────────────────────

    public static Location getRespawnLocation(Player player) {
        if (player == null) {
            return null;
        }
        Method m = PLAYER_GET_RESPAWN != null ? PLAYER_GET_RESPAWN : PLAYER_GET_BED_SPAWN;
        if (m == null) {
            return null;
        }
        try {
            Object val = m.invoke(player);
            return val instanceof Location loc ? loc : null;
        } catch (Throwable t) {
            return null;
        }
    }

    public static void setRespawnLocation(Player player, Location location, boolean force) {
        if (player == null) {
            return;
        }
        Method m = PLAYER_SET_RESPAWN != null ? PLAYER_SET_RESPAWN : PLAYER_SET_BED_SPAWN;
        if (m == null) {
            return;
        }
        try {
            m.invoke(player, location, force);
        } catch (Throwable ignored) {
        }
    }

    // ── Safe Materials ──────────────────────────────────────────────────

    public static Material material(String name, Material fallback) {
        if (name == null) {
            return fallback;
        }
        Material mat = Material.matchMaterial(name);
        return mat != null ? mat : fallback;
    }

    public static Set<Material> materialSet(String... names) {
        Set<Material> set = new LinkedHashSet<>();
        for (String name : names) {
            Material mat = Material.matchMaterial(name);
            if (mat != null) {
                set.add(mat);
            }
        }
        return Collections.unmodifiableSet(set);
    }

    // ── WorldCreator & World lookup ─────────────────────────────────────

    public static boolean hasWorldCreatorOfKey() {
        return WORLD_CREATOR_OF_KEY != null;
    }

    public static WorldCreator createWorldCreator(NamespacedKey key, String fallbackName,
            boolean useNamespacedDimensions) {
        if (useNamespacedDimensions && key != null && WORLD_CREATOR_OF_KEY != null) {
            try {
                Object creator = WORLD_CREATOR_OF_KEY.invoke(null, key);
                if (creator instanceof WorldCreator wc) {
                    return wc;
                }
            } catch (Throwable ignored) {
            }
        }
        String name = fallbackName != null && !fallbackName.isBlank()
                ? fallbackName
                : (key != null ? key.getKey() : "ds_world");
        return new WorldCreator(name);
    }

    public static World getWorld(NamespacedKey key) {
        if (key == null) {
            return null;
        }
        if (BUKKIT_GET_WORLD_BY_KEY != null) {
            try {
                Object val = BUKKIT_GET_WORLD_BY_KEY.invoke(null, key);
                if (val instanceof World world) {
                    return world;
                }
            } catch (Throwable ignored) {
            }
        }
        return Bukkit.getWorld(key.getKey());
    }
}
