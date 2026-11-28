# Theming

The UI keeps three things separate, and each can change on its own:

| Layer | Lives in | Changes |
|---|---|---|
| **Skin** (theme) | `static/themes/<id>.css` + `globalcorp.theme.themes` | colors, gradients, radii, shadows, light/dark |
| **Fonts** | `globalcorp.theme.fonts` | heading/body font pairing |
| **Brand** | `globalcorp.brand` | company name, tagline |

Templates and `globalcorp.css` never hard-code a color or font. Everything goes through
`--gc-*` CSS custom properties, which are also mapped onto Bootstrap's variables.

## Switching at runtime

- **Per deployment:** set `GLOBALCORP_THEME=horizon` (Helm: `--set theme.name=horizon`).
- **Per user:** open *Appearance* from the user menu or the footer. The choice lasts for
  the browser session and survives sign-out, so a presenter can switch personas and keep the skin.
- **Lock it down:** `GLOBALCORP_THEME_USER_SWITCH=false` hides the choice;
  `GLOBALCORP_THEME_FONTS=system` forces one font set everywhere.

## Add a skin (about 5 minutes)

1. Copy `src/main/resources/static/themes/horizon.css` to `static/themes/acme.css`.
2. Change the selector to `[data-gc-theme="acme"]` and edit the token values.
3. Register it in `application.yml`:
   ```yaml
   globalcorp:
     theme:
       themes:
         acme:
           label: Acme
           description: Red and charcoal.
           color-mode: light      # or dark
           fonts: modern          # default font set for this skin
   ```
4. Restart. It appears on the *Appearance* page with a live preview.

Theme files are scoped to `[data-gc-theme="<id>"]`, not `:root`. That lets the Appearance page
preview every skin side by side.

## Add a font set

```yaml
globalcorp:
  theme:
    fonts:
      corporate:
        label: Corporate (IBM Plex)
        heading: "'IBM Plex Serif', Georgia, serif"
        body: "'IBM Plex Sans', system-ui, sans-serif"
        web-font-query: "family=IBM+Plex+Serif:wght@600&family=IBM+Plex+Sans:wght@400;600"
```

`web-font-query` is the Google Fonts css2 query. Leave it blank for system or self-hosted fonts.

## Token reference

| Token | Used for |
|---|---|
| `--gc-primary`, `--gc-primary-rgb`, `--gc-primary-contrast`, `--gc-primary-strong` | buttons, focus rings, links, selection |
| `--gc-accent`, `--gc-accent-rgb`, `--gc-accent-contrast` | logo, avatar, secondary CTA, decorations |
| `--gc-link`, `--gc-link-rgb` | hyperlinks |
| `--gc-bg`, `--gc-surface`, `--gc-surface-alt`, `--gc-input-bg` | page, cards, muted panels, form fields |
| `--gc-text`, `--gc-heading`, `--gc-muted`, `--gc-border` | typography and lines |
| `--gc-nav-bg`, `--gc-nav-text`, `--gc-nav-text-rgb`, `--gc-nav-active`, `--gc-nav-border`, `--gc-nav-toggler-filter` | top navigation |
| `--gc-hero-bg`, `--gc-hero-text` | page banners and login brand panel |
| `--gc-finance`, `--gc-insurance`, `--gc-retail` | per-area accent colors |
| `--gc-positive`, `--gc-negative`, `--gc-warning` | money in/out, statuses |
| `--gc-radius`, `--gc-radius-lg`, `--gc-radius-button`, `--gc-shadow`, `--gc-heading-tracking` | shape and depth |
| `--gc-font-heading`, `--gc-font-body` | set automatically from the active font set |

`*-rgb` tokens are comma-separated channels (`27, 42, 74`). Bootstrap needs them for translucent colors.
