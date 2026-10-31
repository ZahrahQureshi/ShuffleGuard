# Phase 1 verification audit

For each recipe, the first 20 positive pairs were replayed from their saved source tokens and seed. The saved copy tokens, block permutation, and token-to-source-block alignment were compared with the replay. Excerpts show source tokens, copied tokens, and each copied token's source block (`-1` means inserted junk).

## Positive counts by recipe

| Recipe | Code | Text | Total |
|---|---:|---:|---:|
| SHUFFLE_ONLY | 334 | 334 | 668 |
| RENAME_ONLY | 334 | 334 | 668 |
| JUNK_ONLY | 333 | 333 | 666 |
| EASY | 333 | 333 | 666 |
| MEDIUM | 333 | 333 | 666 |
| HARD | 333 | 333 | 666 |

## Seeded replay sample

### SHUFFLE_ONLY (sample n=20)

#### `code_pos_0` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . core ; import java . util . arraylist ; import java . util . list ; import java . util .` | `package shuffleguard . core ; import java . util . arraylist ; ( locale . root ) ; if ( ! clean . isempty` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8]` |

#### `code_pos_6` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . core ; import java . util . arraylist ; import java . util . list ; import java . util .` | `package shuffleguard . core ; import java . util . arraylist ; string > result = new arraylist < > ( words . length` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7]` |

#### `code_pos_12` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . core ; import java . util . arraylist ; import java . util . list ; import java . util .` | `string > result = new arraylist < > ( words . length ) ; for ( string w : words ) { string clean` / `[7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7]` |

#### `code_pos_18` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . core ; import java . util . arraylist ; import java . util . list ; import java . util .` | `( locale . root ) ; if ( ! clean . isempty ( ) ) result . add ( clean ) ; } return` / `[8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8]` |

#### `code_pos_24` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . core ; import java . util . arraylist ; import java . util . list ; import java . util .` | `implements tokenizer { @ override import java . util . list ; import java . util . locale string > result = new arraylist` / `[3, 3, 3, 3, 3, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 7, 7, 7, 7, 7, 7]` |

#### `code_pos_30` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . core ; import java . util . arraylist ; import java . util . list ; import java . util .` | `list < string > tokenize ( string input ) { if ( input = = null | | input . isblank ( ) )` / `[6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6]` |

#### `code_pos_36` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . core ; import java . util . arraylist ; import java . util . list ; import java . util .` | `implements tokenizer { @ override import java . util . list ; import java . util . locale ( locale . root ) ;` / `[3, 3, 3, 3, 3, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 8, 8, 8, 8, 8, 8]` |

#### `code_pos_42` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . core ; import java . util . arraylist ; import java . util . list ; import java . util .` | `( locale . root ) ; if ( ! clean . isempty ( ) ) result . add ( clean ) ; } return` / `[8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8]` |

#### `code_pos_48` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . core ; import java . util . arraylist ; import java . util . list ; import java . util .` | `list < string > tokenize ( string input ) { if ( input = = null | | input . isblank ( ) )` / `[6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6]` |

#### `code_pos_54` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . core ; import java . util . arraylist ; import java . util . list ; import java . util .` | `( locale . root ) ; if ( ! clean . isempty ( ) ) result . add ( clean ) ; } return` / `[8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8]` |

#### `code_pos_60` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . core ; import java . util . arraylist ; import java . util . list ; import java . util .` | `text ; } @ override public import java . util . list ; import java . util . locale public mode mode ( )` / `[5, 5, 5, 5, 5, 5, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 4, 4, 4, 4, 4]` |

#### `code_pos_66` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . core ; import java . util . arraylist ; import java . util . list ; import java . util .` | `string > result = new arraylist < > ( words . length ) ; for ( string w : words ) { string clean` / `[7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7]` |

#### `code_pos_72` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . core ; import java . util . arraylist ; import java . util . list ; import java . util .` | `text ; } @ override public public mode mode ( ) { return mode . import java . util . list ; import java` / `[5, 5, 5, 5, 5, 5, 4, 4, 4, 4, 4, 4, 4, 4, 4, 1, 1, 1, 1, 1, 1, 1, 1, 1]` |

#### `code_pos_78` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . core ; import java . util . arraylist ; import java . util . list ; import java . util .` | `package shuffleguard . core ; import java . util . arraylist ; string > result = new arraylist < > ( words . length` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7]` |

#### `code_pos_84` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . core ; import java . util . arraylist ; import java . util . list ; import java . util .` | `import java . util . list ; import java . util . locale implements tokenizer { @ override ( locale . root ) ;` / `[1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 3, 3, 3, 3, 3, 8, 8, 8, 8, 8, 8]` |

#### `code_pos_90` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . core ; import java . util . arraylist ; import java . util . list ; import java . util .` | `string > result = new arraylist < > ( words . length ) ; for ( string w : words ) { string clean` / `[7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7]` |

#### `code_pos_96` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . core ; import java . util . arraylist ; import java . util . list ; import java . util .` | `text ; } @ override public package shuffleguard . core ; import java . util . arraylist ; implements tokenizer { @ override string` / `[5, 5, 5, 5, 5, 5, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 3, 3, 3, 3, 3, 7]` |

#### `code_pos_102` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . core ; import java . util . arraylist ; import java . util . list ; import java . util .` | `public mode mode ( ) { return mode . list < string > tokenize ( string input ) { if ( input = =` / `[4, 4, 4, 4, 4, 4, 4, 4, 4, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6]` |

#### `code_pos_108` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . core ; import java . util . arraylist ; import java . util . list ; import java . util .` | `text ; } @ override public public mode mode ( ) { return mode . package shuffleguard . core ; import java . util` / `[5, 5, 5, 5, 5, 5, 4, 4, 4, 4, 4, 4, 4, 4, 4, 0, 0, 0, 0, 0, 0, 0, 0, 0]` |

#### `code_pos_114` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . core ; import java . util . arraylist ; import java . util . list ; import java . util .` | `; public class texttokenizer public mode mode ( ) { return mode . string > result = new arraylist < > ( words .` / `[2, 2, 2, 2, 4, 4, 4, 4, 4, 4, 4, 4, 4, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7]` |

Replay and alignment checks: **PASS**

### RENAME_ONLY (sample n=20)

#### `code_pos_1` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . corpus ; import shuffleguard . core . document ; import java . util . * ; public class corpussplit { public` | `package renamed795 . renamed812 ; import renamed795 . renamed819 . renamed798 ; import renamed610 . renamed219 . * ; public class renamed458 { public` / `[0, 0, 0, 0, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 2, 2, 2, 2, 2, 2]` |

#### `code_pos_7` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . corpus ; import shuffleguard . core . document ; import java . util . * ; public class corpussplit { public` | `package renamed795 . renamed812 ; import renamed795 . renamed819 . renamed798 ; import renamed610 . renamed219 . * ; public class renamed458 { public` / `[0, 0, 0, 0, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 2, 2, 2, 2, 2, 2]` |

#### `code_pos_13` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . corpus ; import shuffleguard . core . document ; import java . util . * ; public class corpussplit { public` | `package renamed795 . renamed812 ; import renamed795 . renamed819 . renamed798 ; import renamed610 . renamed219 . * ; public class renamed458 { public` / `[0, 0, 0, 0, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 2, 2, 2, 2, 2, 2]` |

#### `code_pos_19` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . corpus ; import shuffleguard . core . document ; import java . util . * ; public class corpussplit { public` | `package renamed795 . renamed812 ; import renamed795 . renamed819 . renamed798 ; import renamed610 . renamed219 . * ; public class renamed458 { public` / `[0, 0, 0, 0, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 2, 2, 2, 2, 2, 2]` |

#### `code_pos_25` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . corpus ; import shuffleguard . core . document ; import java . util . * ; public class corpussplit { public` | `package renamed795 . renamed812 ; import renamed795 . renamed819 . renamed798 ; import renamed610 . renamed219 . * ; public class renamed458 { public` / `[0, 0, 0, 0, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 2, 2, 2, 2, 2, 2]` |

#### `code_pos_31` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . corpus ; import shuffleguard . core . document ; import java . util . * ; public class corpussplit { public` | `package renamed795 . renamed812 ; import renamed795 . renamed819 . renamed798 ; import renamed610 . renamed219 . * ; public class renamed458 { public` / `[0, 0, 0, 0, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 2, 2, 2, 2, 2, 2]` |

#### `code_pos_37` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . corpus ; import shuffleguard . core . document ; import java . util . * ; public class corpussplit { public` | `package renamed795 . renamed812 ; import renamed795 . renamed819 . renamed798 ; import renamed610 . renamed219 . * ; public class renamed458 { public` / `[0, 0, 0, 0, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 2, 2, 2, 2, 2, 2]` |

#### `code_pos_43` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . corpus ; import shuffleguard . core . document ; import java . util . * ; public class corpussplit { public` | `package renamed795 . renamed812 ; import renamed795 . renamed819 . renamed798 ; import renamed610 . renamed219 . * ; public class renamed458 { public` / `[0, 0, 0, 0, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 2, 2, 2, 2, 2, 2]` |

#### `code_pos_49` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . corpus ; import shuffleguard . core . document ; import java . util . * ; public class corpussplit { public` | `package renamed795 . renamed812 ; import renamed795 . renamed819 . renamed798 ; import renamed610 . renamed219 . * ; public class renamed458 { public` / `[0, 0, 0, 0, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 2, 2, 2, 2, 2, 2]` |

#### `code_pos_55` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . corpus ; import shuffleguard . core . document ; import java . util . * ; public class corpussplit { public` | `package renamed795 . renamed812 ; import renamed795 . renamed819 . renamed798 ; import renamed610 . renamed219 . * ; public class renamed458 { public` / `[0, 0, 0, 0, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 2, 2, 2, 2, 2, 2]` |

#### `code_pos_61` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . corpus ; import shuffleguard . core . document ; import java . util . * ; public class corpussplit { public` | `package renamed795 . renamed812 ; import renamed795 . renamed819 . renamed798 ; import renamed610 . renamed219 . * ; public class renamed458 { public` / `[0, 0, 0, 0, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 2, 2, 2, 2, 2, 2]` |

#### `code_pos_67` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . corpus ; import shuffleguard . core . document ; import java . util . * ; public class corpussplit { public` | `package renamed795 . renamed812 ; import renamed795 . renamed819 . renamed798 ; import renamed610 . renamed219 . * ; public class renamed458 { public` / `[0, 0, 0, 0, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 2, 2, 2, 2, 2, 2]` |

#### `code_pos_73` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . corpus ; import shuffleguard . core . document ; import java . util . * ; public class corpussplit { public` | `package renamed795 . renamed812 ; import renamed795 . renamed819 . renamed798 ; import renamed610 . renamed219 . * ; public class renamed458 { public` / `[0, 0, 0, 0, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 2, 2, 2, 2, 2, 2]` |

#### `code_pos_79` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . corpus ; import shuffleguard . core . document ; import java . util . * ; public class corpussplit { public` | `package renamed795 . renamed812 ; import renamed795 . renamed819 . renamed798 ; import renamed610 . renamed219 . * ; public class renamed458 { public` / `[0, 0, 0, 0, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 2, 2, 2, 2, 2, 2]` |

#### `code_pos_85` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . corpus ; import shuffleguard . core . document ; import java . util . * ; public class corpussplit { public` | `package renamed795 . renamed812 ; import renamed795 . renamed819 . renamed798 ; import renamed610 . renamed219 . * ; public class renamed458 { public` / `[0, 0, 0, 0, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 2, 2, 2, 2, 2, 2]` |

#### `code_pos_91` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . corpus ; import shuffleguard . core . document ; import java . util . * ; public class corpussplit { public` | `package renamed795 . renamed812 ; import renamed795 . renamed819 . renamed798 ; import renamed610 . renamed219 . * ; public class renamed458 { public` / `[0, 0, 0, 0, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 2, 2, 2, 2, 2, 2]` |

#### `code_pos_97` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . corpus ; import shuffleguard . core . document ; import java . util . * ; public class corpussplit { public` | `package renamed795 . renamed812 ; import renamed795 . renamed819 . renamed798 ; import renamed610 . renamed219 . * ; public class renamed458 { public` / `[0, 0, 0, 0, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 2, 2, 2, 2, 2, 2]` |

#### `code_pos_103` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . corpus ; import shuffleguard . core . document ; import java . util . * ; public class corpussplit { public` | `package renamed795 . renamed812 ; import renamed795 . renamed819 . renamed798 ; import renamed610 . renamed219 . * ; public class renamed458 { public` / `[0, 0, 0, 0, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 2, 2, 2, 2, 2, 2]` |

#### `code_pos_109` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . corpus ; import shuffleguard . core . document ; import java . util . * ; public class corpussplit { public` | `package renamed795 . renamed812 ; import renamed795 . renamed819 . renamed798 ; import renamed610 . renamed219 . * ; public class renamed458 { public` / `[0, 0, 0, 0, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 2, 2, 2, 2, 2, 2]` |

#### `code_pos_115` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . corpus ; import shuffleguard . core . document ; import java . util . * ; public class corpussplit { public` | `package renamed795 . renamed812 ; import renamed795 . renamed819 . renamed798 ; import renamed610 . renamed219 . * ; public class renamed458 { public` / `[0, 0, 0, 0, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 2, 2, 2, 2, 2, 2]` |

Replay and alignment checks: **PASS**

### JUNK_ONLY (sample n=20)

#### `code_pos_2` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard }` | `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard } here therefore however` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1]` |

#### `code_pos_8` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard }` | `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard } here therefore however` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1]` |

#### `code_pos_14` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard }` | `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard } appears material additional` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1]` |

#### `code_pos_20` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard }` | `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard } therefore material material` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1]` |

#### `code_pos_26` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard }` | `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard } however additional therefore` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1]` |

#### `code_pos_32` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard }` | `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard } appears however material` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1]` |

#### `code_pos_38` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard }` | `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard } appears therefore material` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1]` |

#### `code_pos_44` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard }` | `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard } therefore additional however` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1]` |

#### `code_pos_50` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard }` | `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard } material therefore here` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1]` |

#### `code_pos_56` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard }` | `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard } therefore additional additional` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1]` |

#### `code_pos_62` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard }` | `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard } therefore additional therefore` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1]` |

#### `code_pos_68` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard }` | `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard } here however appears` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1]` |

#### `code_pos_74` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard }` | `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard } material therefore material` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1]` |

#### `code_pos_80` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard }` | `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard } therefore however therefore` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1]` |

#### `code_pos_86` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard }` | `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard } material material however` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1]` |

#### `code_pos_92` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard }` | `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard } here here additional` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1]` |

#### `code_pos_98` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard }` | `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard } therefore however therefore` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1]` |

#### `code_pos_104` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard }` | `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard } appears however additional` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1]` |

#### `code_pos_110` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard }` | `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard } appears additional here` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1]` |

#### `code_pos_116` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard }` | `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard } however material material` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1]` |

Replay and alignment checks: **PASS**

### EASY (sample n=20)

#### `code_pos_3` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . core ; import java . util . arraylist ; import java . util . list ; import java . util .` | `changed14 ; } @ override public import java . changed8 . list ; import java util . locale public mode ( ) { return` / `[5, 5, 5, 5, 5, 5, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 4, 4, 4, 4, 4, 4]` |

#### `code_pos_9` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . core ; import java . util . arraylist ; import java . util . list ; import java . util .` | `text } @ override public java . util . list import java . util . locale ; public class texttokenizer package shuffleguard . core` / `[5, 5, 5, 5, 5, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 2, 2, 2, 2, 0, 0, 0, 0]` |

#### `code_pos_15` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . core ; import java . util . arraylist ; import java . util . list ; import java . util .` | `list < > tokenize ( string input ) { if ( input = = null | | input . isblank ( ) ) return` / `[6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6]` |

#### `code_pos_21` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . core ; import java . util . arraylist ; import java . util . list ; import java . util .` | `list < string > ( changed9 input ) if ( input = = null changed2 | input . isblank ( ) ) return .` / `[6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6]` |

#### `code_pos_27` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . core ; import java . util . arraylist ; import java . util . list ; import java . util .` | `public mode mode ( ) { return mode . import changed1 . util . list ; import java . util . locale ; class` / `[4, 4, 4, 4, 4, 4, 4, 4, 4, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 2, 2]` |

#### `code_pos_33` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . core ; import java . util . arraylist ; import java . util . list ; import java . util .` | `java util . list ; import java . util . locale text ; changed7 @ override list < string > tokenize ( string input` / `[1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 5, 5, 5, 5, 5, 6, 6, 6, 6, 6, 6, 6, 6]` |

#### `code_pos_39` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . core ; import java . util . arraylist ; import java . util . list ; import java . util .` | `( locale . root ) ; if ( ! clean changed12 isempty ( ) ) result . add ( clean ) ; } return` / `[8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8]` |

#### `code_pos_45` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . core ; import java . util . arraylist ; import java . util . list ; import java . util .` | `; public class texttokenizer ( locale . root ) ; changed4 ( ! clean . isempty ( ) ) result . add ( clean` / `[2, 2, 2, 2, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8]` |

#### `code_pos_51` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . core ; import java . util . arraylist ; import java . util . list ; import java . util .` | `public mode mode ( ) { return changed5 . import changed3 . util . list ; import java . util . locale string >` / `[4, 4, 4, 4, 4, 4, 4, 4, 4, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 7, 7]` |

#### `code_pos_57` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . core ; import java . util . arraylist ; import java . util . list ; import java . util .` | `import java . util . list ; import java . util . locale list < string > tokenize ( string input ) if (` / `[1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6]` |

#### `code_pos_63` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . core ; import java . util . arraylist ; import java . util . list ; import java . util .` | `import java . util . list changed0 java . util . locale public texttokenizer string > result = changed10 arraylist < > ( words` / `[1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 2, 2, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7]` |

#### `code_pos_69` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . core ; import java . util . arraylist ; import java . util . list ; import java . util .` | `import java changed10 util . list ; import java . util . locale string > result = new arraylist < > ( words .` / `[1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7]` |

#### `code_pos_75` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . core ; import java . util . arraylist ; import java . util . list ; import java . util .` | `list < string changed2 tokenize ( string changed16 ) if ( input = = null | | input . isblank ( ) ) return` / `[6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6]` |

#### `code_pos_81` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . core ; import java . util . arraylist ; import java . util . list ; import java . util .` | `import java . util . list ; import java changed7 util . locale string changed2 = new arraylist changed6 ( words . length )` / `[1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7]` |

#### `code_pos_87` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . core ; import java . util . arraylist ; import java . util . list ; import java . util .` | `text ; @ override public list < > tokenize ( string input ) { if ( input changed16 = null | input . isblank` / `[5, 5, 5, 5, 5, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6]` |

#### `code_pos_93` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . core ; import java . util . arraylist ; import java . util . list ; import java . util .` | `; public class texttokenizer implements tokenizer { @ override string result = new arraylist < > ( words . length ) ; string w` / `[2, 2, 2, 2, 3, 3, 3, 3, 3, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7]` |

#### `code_pos_99` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . core ; import java . util . arraylist ; import java . util . list ; import java . util .` | `list < string > tokenize ( string input ) { if ( input = = null | input . isblank ( ) ) return` / `[6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6]` |

#### `code_pos_105` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . core ; import java . util . arraylist ; import java . util . list ; import java . util .` | `package shuffleguard changed14 ; import java . util . ; implements tokenizer { @ override public mode mode ( ) { return mode .` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 3, 3, 3, 3, 3, 4, 4, 4, 4, 4, 4, 4, 4, 4]` |

#### `code_pos_111` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . core ; import java . util . arraylist ; import java . util . list ; import java . util .` | `import java . . list ; import java . util . locale list < string > tokenize ( string input ) { changed4 (` / `[1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6]` |

#### `code_pos_117` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . core ; import java . util . arraylist ; import java . util . list ; import java . util .` | `list < string > tokenize ( input changed10 { if ( input = null | | input isblank ( ) ) return list .` / `[6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6]` |

Replay and alignment checks: **PASS**

### MEDIUM (sample n=20)

#### `code_pos_4` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . corpus ; import shuffleguard . core . document ; import java . util . * ; public class corpussplit { public` | `changed12 renamed785 ( renamed865 ) changed1 ; int renamed110 = renamed140 . size ( ) ; int i60 = n > = therefore however` / `[6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, -1, -1]` |

#### `code_pos_10` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . corpus ; import shuffleguard . core . document ; import java . util . * ; public class corpussplit { public` | `) { renamed10 < however additional round ( renamed110 * NUM changed3 ; int i80 = however appears arraylist < > ( all )` / `[3, 3, 3, 3, -1, -1, 10, 10, 10, 10, 10, 10, 10, 10, 10, 10, -1, -1, 5, 5, 5, 5, 5, 5]` |

#### `code_pos_16` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . corpus ; import shuffleguard . core . document ; import java . util . * ; public class corpussplit { public` | `; public changed0 renamed458 { public final changed14 < renamed798 > renamed148 changed6 public final list < document > possources ; public final list` / `[2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2]` |

#### `code_pos_22` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . corpus ; import shuffleguard . core . document ; import java . util . * ; public class corpussplit { public` | `) { list < appears appears ; import renamed795 . renamed819 . changed15 ; import renamed610 . . * here therefore . renamed328 changed0` / `[3, 3, 3, 3, -1, -1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, -1, -1, 16, 16, 16]` |

#### `code_pos_28` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . corpus ; import shuffleguard . core . document ; import java . util . * ; public class corpussplit { public` | `collections . renamed420 ( changed15 however therefore hashset < changed1 ( ) ; for ( renamed798 renamed100 : indexdocs ) seen . renamed705 (` / `[15, 15, 15, 15, 15, -1, -1, 21, 21, 21, 21, 21, 21, 21, 21, 21, 21, 21, 21, 21, 21, 21, 21, 21]` |

#### `code_pos_34` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . corpus ; import shuffleguard . core . document ; import java . util . * ; public class corpussplit { public` | `floor n * NUM ) changed0 ) : ( int ) math . material material collections . unmodifiablelist ( renamed140 material material public changed15` / `[9, 9, 9, 9, 9, 9, 9, 9, 9, 9, 9, 9, 9, -1, -1, 15, 15, 15, 15, 15, -1, -1, 23, 23]` |

#### `code_pos_40` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . corpus ; import shuffleguard . core . document ; import java . util . * ; public class corpussplit { public` | `i60 ) ) ; this . possources = collections . renamed420 ( shuffled appears however { renamed10 < therefore however . renamed328 ( i60` / `[17, 17, 17, 17, 17, 17, 17, 17, 17, 17, 17, 17, 17, -1, -1, 3, 3, 3, -1, -1, 18, 18, 18, 18]` |

#### `code_pos_46` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . corpus ; import shuffleguard . core . document ; import java . util . * ; public class corpussplit { public` | `changed6 public class renamed458 { public final renamed10 < document > indexdocs ; public final renamed10 < renamed798 > possources ; public final list` / `[2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2]` |

#### `code_pos_52` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . corpus ; import shuffleguard . core . document ; import java . util . * ; public class corpussplit { public` | `collections . renamed420 ( shuffled material material changed3 public class corpussplit { changed7 final < renamed798 > indexdocs public final renamed10 changed11 renamed798 >` / `[15, 15, 15, 15, 15, -1, -1, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2]` |

#### `code_pos_58` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . corpus ; import shuffleguard . core . document ; import java . util . * ; public class corpussplit { public` | `renamed933 ) ) ; this . possources = renamed399 . unmodifiablelist ( shuffled here here round ( renamed110 * NUM ) ; this .` / `[17, 17, 17, 17, 17, 17, 17, 17, 17, 17, 17, 17, 17, -1, -1, 14, 14, 14, 14, 14, 14, 14, 14, 14]` |

#### `code_pos_64` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . corpus ; import shuffleguard . core . document ; import java . util . * ; public class corpussplit { public` | `renamed235 ( n * NUM ) ; int renamed995 = therefore appears ( ) + renamed859 . ( ) changed6 renamed971 . renamed376 material` / `[10, 10, 10, 10, 10, 10, 10, 10, 10, 10, -1, -1, 24, 24, 24, 24, 24, 24, 24, 24, 24, 24, 24, -1]` |

#### `code_pos_70` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . corpus ; import shuffleguard . core . document ; import java . util . * ; public class corpussplit { public` | `. changed4 ( NUM , however however renamed933 ) ) ; this . possources = . renamed420 ( shuffled appears however renamed110 - NUM` / `[16, 16, 16, 16, 16, -1, -1, 17, 17, 17, 17, 17, 17, 17, 17, 17, 17, 17, 17, -1, -1, 12, 12, 12]` |

#### `code_pos_76` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . corpus ; import shuffleguard . core . document ; import java . util . * ; public class corpussplit { public` | `; class changed14 { public final list < document > renamed148 ; public final changed7 < renamed798 > renamed859 ; public final renamed10 <` / `[2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2]` |

#### `code_pos_82` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . corpus ; import shuffleguard . core . document ; import java . util . * ; public class corpussplit { public` | `> = NUM ? renamed198 . max i60 NUM , math . min however material new renamed785 ( seed ) ) ; int n` / `[11, 11, 11, 11, 11, 11, 11, 11, 11, 11, 11, 11, 11, -1, -1, 6, 6, 6, 6, 6, 6, 6, 6, 6]` |

#### `code_pos_88` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . corpus ; import shuffleguard . core . document ; import java . util . * ; public class corpussplit { public` | `round ( changed9 * NUM ) ; int i80 = additional therefore hashset < > ( ) ; for ( document changed10 : renamed148` / `[10, 10, 10, 10, 10, 10, 10, 10, 10, 10, -1, -1, 21, 21, 21, 21, 21, 21, 21, 21, 21, 21, 21, 21]` |

#### `code_pos_94` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . corpus ; import shuffleguard . core . document ; import java . util . * ; public class corpussplit { public` | `. ( i60 , i80 additional additional hashset < changed9 ( ) ; for ( renamed798 d renamed148 ) seen . add ( d` / `[18, 18, 18, 18, 18, -1, -1, 21, 21, 21, 21, 21, 21, 21, 21, 21, 21, 21, 21, 21, 21, 21, 21, 21]` |

#### `code_pos_100` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . corpus ; import shuffleguard . core . document ; import java . util . * ; public class corpussplit { public` | `renamed256 ( n changed15 NUM ) ) : ( int ) renamed198 . appears therefore . renamed328 ( , therefore however i60 ) )` / `[9, 9, 9, 9, 9, 9, 9, 9, 9, 9, 9, 9, 9, -1, -1, 16, 16, 16, 16, -1, -1, 17, 17, 17]` |

#### `code_pos_106` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . corpus ; import shuffleguard . core . document ; import java . util . * ; public class corpussplit { public` | `( renamed110 - NUM , ( changed10 math . additional therefore arraylist < > ( all ) ; renamed399 . shuffle ( shuffled ,` / `[12, 12, 12, 12, 12, 12, 12, 12, 12, -1, -1, 5, 5, 5, 5, 5, 5, 5, 5, 5, 5, 5, 5, 5]` |

#### `code_pos_112` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . corpus ; import shuffleguard . core . document ; import java . util . * ; public class corpussplit { public` | `. sublist ( changed3 , renamed995 material therefore new renamed785 ( renamed865 ) ) ; int changed15 = renamed140 . size ( ) ;` / `[18, 18, 18, 18, 18, 18, -1, -1, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6]` |

#### `code_pos_118` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . corpus ; import shuffleguard . core . document ; import java . util . * ; public class corpussplit { public` | `renamed798 > shuffled = new additional however ( ) changed15 } changed16 here additional ; import renamed795 . core . changed4 ; import java` / `[4, 4, 4, 4, 4, -1, -1, 25, 25, 25, 25, 25, -1, -1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1]` |

Replay and alignment checks: **PASS**

### HARD (sample n=20)

#### `code_pos_5` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard }` | `package renamed795 . renamed89 changed4 public enum changed6 { renamed478 , renamed220 , renamed946 changed0 renamed139 , renamed700 renamed727 } additional therefore appears appears` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1, -1]` |

#### `code_pos_11` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard }` | `package renamed795 . renamed89 changed13 public enum changed1 renamed478 , , renamed946 , renamed139 , changed7 renamed727 } however therefore additional however here` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1, -1, -1]` |

#### `code_pos_17` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard }` | `package changed3 . renamed89 ; public enum renamed142 { renamed478 , renamed220 renamed946 renamed139 , renamed700 , renamed727 } therefore therefore however however therefore` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1, -1, -1]` |

#### `code_pos_23` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard }` | `package renamed795 changed16 renamed89 ; public changed7 renamed142 { renamed478 , renamed220 , renamed946 , renamed139 , renamed700 , renamed727 } therefore however however` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1]` |

#### `code_pos_29` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard }` | `package renamed795 . renamed89 ; public enum renamed142 { renamed478 renamed220 , renamed946 , renamed139 , renamed700 , renamed727 } appears additional therefore appears` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1, -1]` |

#### `code_pos_35` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard }` | `changed10 renamed795 . ; enum renamed142 changed5 renamed478 , renamed220 , renamed946 , changed0 changed15 changed7 , renamed727 } material additional however here however` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1, -1, -1]` |

#### `code_pos_41` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard }` | `package renamed795 changed10 renamed89 ; enum renamed142 { renamed478 , renamed220 , renamed946 , renamed139 changed16 renamed700 , } additional material additional material however` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1, -1, -1]` |

#### `code_pos_47` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard }` | `renamed795 . renamed89 changed14 public enum renamed142 changed16 changed4 , renamed946 , renamed139 , renamed700 , changed14 changed12 therefore here here additional appears` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1, -1, -1]` |

#### `code_pos_53` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard }` | `package renamed795 . renamed89 ; changed13 enum renamed142 changed0 renamed478 , renamed220 changed13 renamed946 renamed139 , renamed700 changed16 } appears here additional appears here` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1, -1, -1]` |

#### `code_pos_59` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard }` | `package renamed795 . renamed89 public enum { renamed478 , renamed220 renamed946 , renamed139 , renamed700 , renamed727 } here however however additional material` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1, -1, -1]` |

#### `code_pos_65` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard }` | `package renamed795 . renamed89 ; enum renamed142 { renamed478 , renamed220 , renamed946 renamed139 renamed700 , renamed727 } therefore here however material material` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1, -1, -1]` |

#### `code_pos_71` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard }` | `package renamed795 . renamed89 ; public enum renamed142 { renamed478 , renamed220 renamed946 renamed139 , renamed700 , renamed727 material here material appears however` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1, -1, -1]` |

#### `code_pos_77` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard }` | `changed10 renamed795 changed9 renamed89 ; public enum changed12 renamed478 , renamed220 renamed946 , renamed139 , changed7 , changed11 } therefore therefore here material material` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1, -1, -1]` |

#### `code_pos_83` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard }` | `package renamed795 . renamed89 ; public enum renamed142 { renamed478 , renamed220 , renamed946 , renamed139 , renamed727 } here here material material material` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1, -1, -1]` |

#### `code_pos_89` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard }` | `package renamed795 . renamed89 ; public enum renamed142 { renamed478 , renamed220 renamed946 , , renamed700 , renamed727 changed3 however additional appears material material` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1, -1, -1]` |

#### `code_pos_95` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard }` | `package renamed795 . renamed89 changed14 renamed142 { changed10 , changed5 , renamed946 , renamed139 , renamed700 , changed1 } however additional here appears appears` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1, -1, -1]` |

#### `code_pos_101` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard }` | `package renamed795 . renamed89 ; public changed5 renamed142 { changed11 , renamed220 , renamed946 changed9 , renamed700 , renamed727 } additional however additional here` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1, -1]` |

#### `code_pos_107` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard }` | `package renamed795 . renamed89 ; enum changed0 { renamed478 , renamed946 , renamed139 , renamed700 , renamed727 } material however additional appears therefore` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1, -1, -1]` |

#### `code_pos_113` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard }` | `package renamed795 . renamed89 ; changed15 enum renamed142 { , renamed220 , renamed946 , renamed139 changed1 renamed700 , renamed727 } therefore here additional here` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1, -1]` |

#### `code_pos_119` — PASS

| Source excerpt | Copy excerpt / source-block IDs |
|---|---|
| `package shuffleguard . inject ; public enum recipe { shuffle_only , rename_only , junk_only , easy , medium , hard }` | `package renamed795 changed1 renamed89 ; public enum renamed142 { renamed478 , renamed220 , , renamed139 , renamed700 , } however here additional however appears` / `[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, -1, -1, -1, -1, -1]` |

Replay and alignment checks: **PASS**

## Negative span check

Unique negative pairs checked: 26; observed maximum longest common contiguous token span: 8; stated bound: 8. **PASS**

Failures across sampled positive replays/alignment checks: 0. Overall: **PASS**. The paired excerpts and block-ID traces provide a visual spot-check; the seeded replay and exact metadata comparisons are the primary alignment validation.
