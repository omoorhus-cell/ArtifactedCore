package org.tekkabyte.artifactedCore.upgrades;

import java.util.List;

public final class ArmorItemTemplates {
    public static final Template LEATHER = new Template("Leather", "&#84CC16Leather", List.of("&8armor", "&7", "&#84CC16Starter armor tier."));
    public static final Template CHAIN = new Template("Chain", "&#3B82F6Chain", List.of("&8armor", "&7", "&#3B82F6Mid armor tier."));
    public static final Template IRON = new Template("Iron", "&#8B5CF6Iron", List.of("&8armor", "&7", "&#8B5CF6High armor tier."));
    public static final Template DIAMOND = new Template("Diamond", "&#EF4444Diamond", List.of("&8armor", "&7", "&#EF4444Final armor tier."));

    private ArmorItemTemplates() {}

    public record Template(String plainName, String styledName, List<String> styledLore) {}
}
