# SkyFramework Shops (`sf_shops`)

Tiendas de bloque para Minecraft 1.21.1, en **Fabric** y **NeoForge** (un jar por loader, generados desde una única
base de código). Cada oferta se paga con **dinero**, usando un mod de economía si hay alguno instalado, o con
**trueque de objetos**.

| Jar | Loader |
|---|---|
| `fabric/build/libs/sf_shops-fabric-1.1.0.jar` | Fabric |
| `neoforge/build/libs/sf_shops-neoforge-1.1.0.jar` | NeoForge |

Licencia: GPL-3.0. Autor: SkyFramework.

## Instalación y requisitos

Hay que instalarlo **en el servidor y en los clientes**, porque tiene bloques y pantallas propias. Funciona en servidor
dedicado y en un jugador.

| | Fabric | NeoForge |
|---|---|---|
| Minecraft / Java | 1.21.1 / 21 | 1.21.1 / 21 |
| Loader | Fabric Loader 0.19.3+ y Fabric API | NeoForge 21.1+ (probado con 21.1.265) |
| Obligatorio | nada más | nada más |
| Opcional | CobbleDollars, cualquier mod con Common Economy API | CobbleDollars, Numismatic Overhaul |

**Funciona con y sin Cobblemon.** Ningún mod de dinero es obligatorio: en Fabric van en `suggests` y en NeoForge como
`type="optional"`. Si no hay ninguno, las tiendas funcionan solo con trueque y la opción de dinero no aparece.

## Los dos tipos de tienda

### Tienda de jugador

- Se fabrica con la receta de abajo. **El que la coloca es el dueño.**
- **Dueño: clic derecho** para abrir el panel de gestión (ofertas, stock y botón «Caja de ingresos»).
- **Resto de jugadores: clic derecho** para ver el escaparate y comprar.
- Solo el dueño puede romperla, y también los admins (nivel 2) para moderar.
- **Al romperla no se pierde nada:** el objeto de la tienda guarda dentro las ofertas, el stock y los ingresos, como un
  shulker, y va directo al inventario de quien la rompe (a sus pies si está lleno). Al volver a colocarla está todo
  igual, y quien la coloca pasa a ser el dueño. Si desaparece de otra forma (`/setblock`, o una explosión con la
  protección desactivada), el objeto con su contenido cae al suelo.
- **Stock de 54 huecos** (6 filas de 9). Las tiendas hechas con la versión anterior (27 huecos) cargan igual: lo que
  había sigue en los mismos huecos.
- **Caja de ingresos (54 huecos):** lo que pagan los clientes (objetos y dinero) se acumula en la tienda aunque el dueño
  esté desconectado. El dueño saca los objetos y pulsa «Retirar» para pasar el dinero a su cuenta. «Volver» regresa al
  panel de la tienda.
- **Sin stock:** la oferta sigue visible para los clientes, atenuada y con el botón gris «Sin stock». Si el dueño
  está conectado, recibe un aviso en el chat cuando una oferta se agota, y en su panel ve cuántas ofertas no tienen
  stock.

### Tienda de administrador

- Stock **infinito**. No se fabrica: se consigue con `/sf_shops give admin` o en la pestaña creativa.
- **Clic derecho** para el escaparate (todos). **Mayúsculas + clic derecho con la mano vacía** para la gestión (solo
  admins de nivel 2).
- Solo los admins la rompen. Siempre resiste explosiones.

## Ofertas

- Cada oferta tiene el **objeto que se vende**, cuya cantidad es lo que se entrega por compra y conserva componentes
  como nombres y encantamientos, y un **precio**:
  - **dinero** (una cantidad), o
  - **trueque**: hasta **3** objetos con su cantidad.
- **En el panel de gestión:**
  - Las ranuras de la fila de arriba son **plantillas**: al poner un objeto encima se copia con su cantidad **sin
    gastarlo**. Clic derecho con un objeto suma 1, clic derecho sin objeto resta 1 y clic izquierdo sin objeto vacía la
    ranura.
  - «PRECIO» tiene dos botones, «Dinero» y «Objetos»; el activo se ve en verde. El precio en dinero se escribe en la
    casilla y se fija con «Fijar» o con Enter. Las ranuras de trueque se atenúan cuando el precio es en dinero.
  - `<` y `>` cambian de oferta, `+` crea una y `-` borra la seleccionada.
  - Con Mayúsculas + clic en tu inventario, los objetos van al **stock** (54 huecos). En la tienda de administrador,
    lo ponen como objeto que se vende.
- **Comparación del trueque:** por defecto el objeto entregado debe ser idéntico al pedido (tipo y componentes). Con
  `barterMatchComponents: false` basta con que sea el mismo tipo.

## Comprar

1. En el escaparate, «Comprar» abre la **ventana de compra**. Todavía no se cobra nada.
2. Eliges el **número de compras** con `-` y `+` (con Mayúsculas, de 10 en 10) o con «Máx».
3. La ventana enseña siempre:
   - lo que **recibes** (compras × unidades por compra);
   - lo que **pagas** (importe total, o cada objeto de trueque multiplicado);
   - cómo te queda el **saldo**, o cuántos objetos de trueque tienes y cuántos te quedarían.
4. «**Confirmar compra**» compra. «Cancelar», la X o Esc cierran sin comprar.

«Máx» pone el menor de estos valores:
- las compras que permite el stock;
- las que puedes pagar (dinero u objetos);
- las que caben en tu inventario;
- las que caben en la caja de ingresos de la tienda (pagos en objetos);
- el tope `maxPurchaseQuantity` (64 por defecto).

En la tienda de administrador el stock es infinito, así que limitan el resto. Si no llega para ninguna compra, sale el
motivo en rojo y «Confirmar compra» queda bloqueado.

## Receta (tienda de jugador)

```
 E      E = esmeralda
PCP     P = tablones (cualquiera), C = cofre (#c:chests/wooden)
PGP     G = cristal (#c:glass_blocks)
```

Para cambiarla, un datapack con `data/sf_shops/recipe/player_shop.json`.

## Comandos (nivel de permiso 2)

| Comando | Qué hace |
|---|---|
| `/sf_shops give admin [jugadores] [cantidad]` | Da tiendas de administrador |
| `/sf_shops give player [jugadores] [cantidad]` | Da tiendas de jugador |
| `/sf_shops reload` | Recarga `config/sf_shops.json` y vuelve a elegir el mod de dinero |
| `/sf_shops economy` | Dice qué mod de dinero se está usando |

## Configuración: `config/sf_shops.json`

El formato es el mismo en los dos loaders.

```json
{
  "maxOffers": 9,
  "moneyEnabled": true,
  "economy": "auto",
  "commonEconomyCurrency": "",
  "barterMatchComponents": true,
  "notifyOwnerOutOfStock": true,
  "explosionProof": true,
  "purchaseCooldownTicks": 4,
  "maxPurchaseQuantity": 64
}
```

| Opción | Descripción |
|---|---|
| `maxOffers` | Ofertas máximas por tienda (1-27). |
| `moneyEnabled` | `false` desactiva por completo el pago con dinero. |
| `economy` | `auto` (el primero disponible), `cobbledollars`, `common_economy_api`, `numismatic`, `vault` o `none`. |
| `commonEconomyCurrency` | Solo para Common Economy API: id de la moneda. Vacío = la primera que haya. |
| `barterMatchComponents` | Trueque exacto (tipo + componentes) o solo por tipo. |
| `notifyOwnerOutOfStock` | Aviso por chat al dueño cuando una oferta se agota. |
| `explosionProof` | Las tiendas de jugador resisten explosiones. Las de administrador, siempre. |
| `purchaseCooldownTicks` | Ticks mínimos entre dos compras del mismo jugador (protege contra clics rápidos). |
| `maxPurchaseQuantity` | Compras máximas de una oferta de golpe en la ventana de compra (1-10000). |

Los pistones nunca mueven las tiendas, porque son bloques con block entity, y las tolvas no pueden meter ni sacar
nada. El Wither y el dragón no las rompen (etiquetas `wither_immune` y `dragon_immune`).

## Mods de dinero compatibles

Todos se usan **por reflexión**: ninguno es dependencia y, si no está instalado, no puede provocar errores. El orden en
`auto` es el de la tabla.

| Proveedor | Loader | Cómo se usa (comprobado en los jars) |
|---|---|---|
| **CobbleDollars** 2.0.0+Beta-5.1 | Fabric y NeoForge | `fr.harmex.cobbledollars.common.utils.extensions.PlayerExtensionKt.getCobbleDollars(Player): BigInteger` y `setCobbleDollars(Player, BigInteger)`. No tiene API pública documentada; el saldo vive en los datos sincronizados del jugador. |
| **Common Economy API** (Patbox) | Fabric | `eu.pb4.common.economy.api.CommonEconomy`, `EconomyAccount` (`balance`, `canDecreaseBalance`, `decreaseBalance`, `increaseBalance`). Es la API común de economía de Fabric: **cualquier mod de dinero que la implemente funciona**. |
| **Numismatic Overhaul** (port NeoForge 2.0.1) | NeoForge | `tallestred.numismaticoverhaul.cap.CurrencyHolder.getValue/setValue(Player, long)` |
| **Vault** (plugins de Bukkit) | Servidores híbridos (Arclight, Mohist, Youer…) | Proveedor `net.milkbowl.vault.economy.Economy` a través de `Bukkit.getServicesManager()`. **No se ha podido probar.** |

## Seguridad de las compras

- El cliente **solo** envía «oferta N, cantidad Q». El servidor no se fía de lo que muestra la ventana: recalcula el
  precio total (sin desbordes), el stock, los fondos y el espacio, y lo valida todo en su hilo principal, así que
  nunca hay dos compras a la vez sobre la misma tienda. Si la vista del cliente estaba vieja (otro cliente compró
  antes), la compra se rechaza con el motivo y la vista se actualiza.
- **Cada compra de Q unidades es atómica.** Primero se simula todo sobre copias: cobro en objetos, salida del stock, entrada en el
  inventario del cliente y en la caja de ingresos. Si algo falta o no cabe, se cancela sin cambiar nada. Si todo
  cuadra, se cobra el dinero (lo único que aún podría fallar) y se vuelcan las copias sobre lo real en el mismo tick.
  Cerrar la pantalla o desconectarse no puede dejar una compra a medias.
- **Inventario lleno:** la compra se bloquea con un mensaje. Nunca se tiran objetos al suelo.
- **Clics rápidos:** hay un tiempo mínimo entre compras del mismo jugador, configurable.
- **Persistencia:** todo se guarda en el NBT del bloque, así que sobrevive a reinicios y a la descarga de chunks.

## Compilar

```
./gradlew build
```

Se usa Architectury Loom (`common` / `fabric` / `neoforge`), **sin Architectury API** en tiempo de ejecución. Todo lo
que depende del loader está detrás de la interfaz `Platform`:
- registro;
- red;
- apertura de menús con datos;
- pestaña creativa;
- comandos;
- carpeta de config.

Para probar con dinero en desarrollo: `./gradlew :fabric:runServer -Pwith_cobbledollars=true`, o `:neoforge:…`.
Carga Cobblemon y CobbleDollars solo en la ejecución, nunca en el jar. Hacen falta los jars de CobbleDollars en
`libs/`, que no se suben al repositorio.

## Pruebas ya hechas (automáticas, en servidor y cliente de desarrollo)

Versión con 54 huecos, tema nuevo y ventana de compra (cliente en español, ventana de 1280×720, la escala de interfaz
más ajustada: 240 de alto):

| Prueba | Fabric | NeoForge |
|---|---|---|
| Las 4 pantallas y la ventana de compra caben y se ven bien | ✅ | solo la ventana de compra |
| Compra múltiple con dinero, «Máx» limitado por el stock: importe y stock exactos | ✅ | ✅ |
| Compra múltiple por trueque, «Máx» limitado por tus objetos o por el stock | ✅ | ✅ |
| «Máx» limitado por el saldo, por el sitio del inventario y por la caja de ingresos llena | ✅ | |
| Inventario lleno o caja llena: aviso en rojo y «Confirmar» bloqueado | ✅ | |
| Cancelar no cobra nada | ✅ | |
| Paquetes manipulados (cantidad 0, negativa, mayor que el tope o que el stock, oferta inexistente, caja llena): no cambia nada | ✅ | |
| Tienda de admin: compra múltiple limitada por el inventario | ✅ | |
| Stock en los huecos 28-54; tienda con el formato antiguo de 27 huecos carga igual | ✅ | |
| Romper y recolocar con los 54 huecos llenos: stock, dinero, dueño y ofertas intactos | ✅ | |
| El inventario del cliente coincide con el del servidor tras comprar (también el inventario principal, no solo la barra) | ✅ | |
| El saldo del escaparate se actualiza solo si cambia con la tienda abierta | ✅ | |
| Arranca sin Cobblemon ni CobbleDollars (solo trueque) | ✅ | ✅ (servidor) |

Versión 1.0.0:

| Prueba | Fabric | NeoForge |
|---|---|---|
| Compila y arranca (servidor y cliente) sin Cobblemon ni CobbleDollars: solo trueque, sin errores | ✅ | ✅ |
| Detecta CobbleDollars por reflexión | ✅ | ✅ |
| Trueque: 2 compras correctas, la 3.ª «Sin stock»; stock e ingresos exactos | ✅ | ✅ |
| Dinero: cobra el importe exacto, rechaza sin saldo, acumula en la caja | ✅ | ✅ |
| Doble clic en el mismo tick: solo una compra | ✅ | |
| Inventario lleno: compra bloqueada, nada cambia, nada al suelo | ✅ | |
| Persistencia tras reiniciar el servidor | ✅ | |
| Quitar la tienda: el objeto conserva ofertas, stock e ingresos | ✅ | |
| Romperla el dueño: el objeto va a su inventario con todo dentro | ✅ | |
| El dueño abre la gestión y el resto el escaparate; la de admin vende sin límite | ✅ | |
| Retirar dinero de la caja (y no poder retirarlo dos veces) | ✅ | |
| Panel: crear oferta, plantilla fantasma (sin gastar el objeto), precio, Mayús + clic al stock | ✅ | |
| Tolvas: no pueden meter ni sacar nada | ✅ | |

## Pruebas manuales (en cada loader)

Hacen falta dos jugadores: **A** (dueño) y **B** (cliente), y CobbleDollars instalado salvo donde se diga.

1. **Dinero, 1 compra:** A crea una oferta (p. ej. 16 troncos), elige «Dinero», escribe 50, pulsa «Fijar» y mete stock.
   B pulsa «Comprar»: la ventana enseña «Recibes 16», «Pagas 50» y su saldo antes → después. B confirma: el saldo baja
   50, recibe 16 troncos y la caja de ingresos de A tiene 50.
2. **Dinero, varias compras:** B pone 3 con `+` y confirma: paga 150 y recibe 48.
3. **Trueque, 1 y varias:** A crea una oferta con «Objetos» y 3 de hierro como precio. B (con 9 de hierro) compra 1 y
   luego 2: pierde 3 y 6 de hierro, y la ventana enseña «Tienes 9→6» antes de confirmar. El hierro aparece en la caja
   de A.
4. **Máx:** B pulsa «Máx» y comprueba que pone el menor límite. Debajo sale el motivo («lo limita el stock / tu dinero /
   tus objetos / el sitio en tu inventario»).
5. **Límite por stock:** A deja stock para 2 compras; «Máx» pone 2 y `+` no deja pasar de ahí.
6. **Límite por saldo:** B con dinero para 2 compras; «Máx» pone 2.
7. **Inventario lleno:** B llena el inventario. La ventana dice «No cabe en tu inventario» en rojo y «Confirmar» está
   bloqueado. Con sitio para pocas compras, «Máx» se queda en esas.
8. **Cancelar:** B abre la ventana, pone 5 y pulsa «Cancelar» (prueba también la X y Esc): no se cobra nada.
9. **Stock agotado:** B compra todo. La oferta queda atenuada con «Sin stock», A recibe el aviso en el chat y ve el chip
   rojo en su panel. A rellena el stock y B puede volver a comprar.
10. **Tienda antigua:** con un mundo que tenga tiendas hechas con la 1.0.0 (27 huecos), instala esta versión y abre una:
    el stock y los ingresos siguen ahí, y ahora tiene 54 huecos.
11. **Romper y recolocar con el stock lleno:** A llena los 54 huecos, rompe la tienda (el objeto va a su inventario y el
    tooltip muestra el contenido) y la coloca en otro sitio: todo sigue igual.
12. **Tienda de administrador:** `/sf_shops give admin`, configúrala con Mayúsculas + clic derecho **con la mano vacía**
    y compra varias de golpe: stock ilimitado; «Máx» lo limitan tu dinero, tu inventario o el tope de 64. Un jugador
    sin permisos no puede gestionarla ni romperla.
13. **Sin CobbleDollars:** quítalo (y Cobblemon). El mod arranca sin errores y `/sf_shops economy` dice que no hay
    proveedor. Las ofertas con dinero no aparecen a los clientes, el botón «Dinero» está bloqueado y el trueque (también
    varias compras de golpe) sigue funcionando.
14. **Sin Cobblemon:** igual que el anterior; el mod no depende de Cobblemon para nada.
15. **Reiniciar el servidor:** tras reiniciar, las ofertas, el stock, los ingresos y el dueño siguen igual.

## Links

- Issues and suggestions: https://github.com/SkyFrameworkTeam/SkyFrameworkMods-Issues/issues
- Discord: TODO(Javi): add the SkyFramework Discord invite.
- How this mod was made (AI assistance): [AI_DISCLOSURE.md](AI_DISCLOSURE.md)
- Design notes: [DESIGN.md](DESIGN.md)
