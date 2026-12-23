package dev.effectmenu.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import dev.effectmenu.ApplyEffectPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;

public class EffectScreen extends Screen {
	private static final int COLS = 2;
	private static final int ROWS = 4;
	private static final int PER_PAGE = COLS * ROWS;

	private final List<Holder.Reference<MobEffect>> all = new ArrayList<>();
	private List<Holder.Reference<MobEffect>> filtered = new ArrayList<>();
	private final List<Button> gridButtons = new ArrayList<>();
	private final List<Holder.Reference<MobEffect>> gridEffects = new ArrayList<>();

	private Holder.Reference<MobEffect> selected;
	private String searchText = "";
	private String durationText = "60";
	private String levelText = "1";
	private boolean particles = true;
	private int page = 0;

	private Button info;
	private Button prevButton;
	private Button nextButton;
	private Button pageButton;
	private int gridLeft;
	private int gridTop;

	public EffectScreen() {
		super(Component.literal("Effect Menu"));
		BuiltInRegistries.MOB_EFFECT.listElements().forEach(all::add);
		all.sort(Comparator.comparing(h -> nameOf(h).toLowerCase(Locale.ROOT)));
		applyFilter();
	}

	private static String nameOf(Holder.Reference<MobEffect> h) {
		return h.value().getDisplayName().getString();
	}

	private static String idOf(Holder.Reference<MobEffect> h) {
		return String.valueOf(BuiltInRegistries.MOB_EFFECT.getKey(h.value()));
	}

	private int maxPage() {
		return Math.max(0, (filtered.size() - 1) / PER_PAGE);
	}

	private void applyFilter() {
		String q = searchText.trim().toLowerCase(Locale.ROOT);
		filtered = all.stream()
				.filter(h -> q.isEmpty() || nameOf(h).toLowerCase(Locale.ROOT).contains(q) || idOf(h).contains(q))
				.toList();
		page = Math.min(page, maxPage());
	}

	@Override
	protected void init() {
		gridButtons.clear();
		gridEffects.clear();

		int w = 240;
		int left = this.width / 2 - w / 2;
		int top = Math.max(6, (this.height - 270) / 2);
		gridLeft = left;
		gridTop = top + 50;

		info = addRenderableWidget(Button.builder(Component.empty(), b -> {}).bounds(left, top, w, 20).build());
		info.active = false;
		updateInfo();

		EditBox search = addRenderableWidget(new EditBox(this.font, left, top + 24, w, 20, Component.literal("Search")));
		search.setHint(Component.literal("Search effects..."));
		search.setValue(searchText);
		search.setResponder(s -> {
			searchText = s;
			page = 0;
			applyFilter();
			refreshGrid();
		});

		// page controls
		int navY = top + 148;
		prevButton = addRenderableWidget(Button.builder(Component.literal("<"), b -> {
			page = Math.max(0, page - 1);
			refreshGrid();
		}).bounds(left, navY, 72, 20).build());
		pageButton = addRenderableWidget(Button.builder(Component.empty(), b -> {}).bounds(left + 76, navY, 88, 20).build());
		pageButton.active = false;
		nextButton = addRenderableWidget(Button.builder(Component.literal(">"), b -> {
			page = Math.min(maxPage(), page + 1);
			refreshGrid();
		}).bounds(left + 168, navY, 72, 20).build());

		// duration + level
		EditBox duration = addRenderableWidget(new EditBox(this.font, left, top + 174, 116, 20, Component.literal("Duration")));
		duration.setHint(Component.literal("Seconds or inf"));
		duration.setValue(durationText);
		duration.setResponder(s -> durationText = s);

		EditBox level = addRenderableWidget(new EditBox(this.font, left + 124, top + 174, 116, 20, Component.literal("Level")));
		level.setHint(Component.literal("Level (1-255)"));
		level.setMaxLength(3);
		level.setValue(levelText);
		level.setResponder(s -> levelText = s);

		// action buttons
		addRenderableWidget(Button.builder(particlesLabel(), b -> {
			particles = !particles;
			b.setMessage(particlesLabel());
		}).bounds(left, top + 198, 116, 20).build());

		addRenderableWidget(Button.builder(Component.literal("Apply"), b -> {
			if (selected != null) {
				send(idOf(selected), parseTicks(), parseAmplifier());
			}
		}).bounds(left + 124, top + 198, 116, 20).build());

		addRenderableWidget(Button.builder(Component.literal("Remove selected"), b -> {
			if (selected != null) {
				send(idOf(selected), 0, 0);
			}
		}).bounds(left, top + 222, 116, 20).build());

		addRenderableWidget(Button.builder(Component.literal("Clear all"), b -> send("", 0, 0))
				.bounds(left + 124, top + 222, 116, 20).build());

		addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose())
				.bounds(left, top + 246, w, 20).build());

		refreshGrid();
	}

	private Component particlesLabel() {
		return Component.literal("Particles: " + (particles ? "On" : "Off"));
	}

	private void updateInfo() {
		if (info != null) {
			info.setMessage(selected == null
					? Component.literal("Effect Menu - pick an effect")
					: Component.literal("Selected: " + nameOf(selected)));
		}
	}

	private Component labelFor(Holder.Reference<MobEffect> h) {
		return Component.literal((h == selected ? "> " : "") + nameOf(h));
	}

	private void refreshGrid() {
		for (Button b : gridButtons) {
			removeWidget(b);
		}
		gridButtons.clear();
		gridEffects.clear();

		int start = page * PER_PAGE;
		for (int i = 0; i < PER_PAGE; i++) {
			int idx = start + i;
			if (idx >= filtered.size()) {
				break;
			}
			Holder.Reference<MobEffect> h = filtered.get(idx);
			int col = i % COLS;
			int row = i / COLS;
			Button b = Button.builder(labelFor(h), btn -> {
				selected = h;
				updateInfo();
				updateLabels();
			}).bounds(gridLeft + col * 122, gridTop + row * 24, 118, 20).build();
			gridButtons.add(addRenderableWidget(b));
			gridEffects.add(h);
		}

		pageButton.setMessage(Component.literal("Page " + (page + 1) + "/" + (maxPage() + 1)));
		prevButton.active = page > 0;
		nextButton.active = page < maxPage();
	}

	private void updateLabels() {
		for (int i = 0; i < gridButtons.size(); i++) {
			gridButtons.get(i).setMessage(labelFor(gridEffects.get(i)));
		}
	}

	/** Seconds -> ticks. "inf" = -1 (infinite). Empty = 30 seconds. */
	private int parseTicks() {
		String s = durationText.trim().toLowerCase(Locale.ROOT);
		if (s.startsWith("inf")) {
			return -1;
		}
		if (s.isEmpty()) {
			return 30 * 20;
		}
		try {
			long seconds = Math.min(Math.max(Long.parseLong(s), 1L), 1_000_000L);
			return (int) (seconds * 20L);
		} catch (NumberFormatException e) {
			return 30 * 20;
		}
	}

	/** Shown level (1-255) -> amplifier (0-254). */
	private int parseAmplifier() {
		try {
			int level = Integer.parseInt(levelText.trim());
			return Math.min(Math.max(level, 1), 255) - 1;
		} catch (NumberFormatException e) {
			return 0;
		}
	}

	private void send(String effectId, int ticks, int amplifier) {
		ClientPlayNetworking.send(new ApplyEffectPayload(effectId, ticks, amplifier, particles));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
