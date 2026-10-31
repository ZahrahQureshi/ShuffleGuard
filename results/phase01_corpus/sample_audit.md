# Phase 1 sample audit

For each recipe, inspected the first 20 positive generated pairs (or all available if fewer). Alignment validity checks that each copy token has exactly one annotation and each annotation is either junk (-1) or a valid source block. The first eight source and copy tokens are shown as a compact diff sample.

## SHUFFLE_ONLY (n=20)

- `code_pos_0`: alignment PASS; source: `package shuffleguard . core ; import java .`; copy: `package shuffleguard . core ; import java .`
- `code_pos_6`: alignment PASS; source: `package shuffleguard . core ; import java .`; copy: `package shuffleguard . core ; import java .`
- `code_pos_12`: alignment PASS; source: `package shuffleguard . core ; import java .`; copy: `string > result = new arraylist < >`
- `code_pos_18`: alignment PASS; source: `package shuffleguard . core ; import java .`; copy: `( locale . root ) ; if (`
- `code_pos_24`: alignment PASS; source: `package shuffleguard . core ; import java .`; copy: `implements tokenizer { @ override import java .`
- `code_pos_30`: alignment PASS; source: `package shuffleguard . core ; import java .`; copy: `list < string > tokenize ( string input`
- `code_pos_36`: alignment PASS; source: `package shuffleguard . core ; import java .`; copy: `implements tokenizer { @ override import java .`
- `code_pos_42`: alignment PASS; source: `package shuffleguard . core ; import java .`; copy: `( locale . root ) ; if (`
- `code_pos_48`: alignment PASS; source: `package shuffleguard . core ; import java .`; copy: `list < string > tokenize ( string input`
- `code_pos_54`: alignment PASS; source: `package shuffleguard . core ; import java .`; copy: `( locale . root ) ; if (`
- `code_pos_60`: alignment PASS; source: `package shuffleguard . core ; import java .`; copy: `text ; } @ override public import java`
- `code_pos_66`: alignment PASS; source: `package shuffleguard . core ; import java .`; copy: `string > result = new arraylist < >`
- `code_pos_72`: alignment PASS; source: `package shuffleguard . core ; import java .`; copy: `text ; } @ override public public mode`
- `code_pos_78`: alignment PASS; source: `package shuffleguard . core ; import java .`; copy: `package shuffleguard . core ; import java .`
- `code_pos_84`: alignment PASS; source: `package shuffleguard . core ; import java .`; copy: `import java . util . list ; import`
- `code_pos_90`: alignment PASS; source: `package shuffleguard . core ; import java .`; copy: `string > result = new arraylist < >`
- `code_pos_96`: alignment PASS; source: `package shuffleguard . core ; import java .`; copy: `text ; } @ override public package shuffleguard`
- `code_pos_102`: alignment PASS; source: `package shuffleguard . core ; import java .`; copy: `public mode mode ( ) { return mode`
- `code_pos_108`: alignment PASS; source: `package shuffleguard . core ; import java .`; copy: `text ; } @ override public public mode`
- `code_pos_114`: alignment PASS; source: `package shuffleguard . core ; import java .`; copy: `; public class texttokenizer public mode mode (`

Alignment check: **PASS**

## RENAME_ONLY (n=20)

- `code_pos_1`: alignment PASS; source: `package shuffleguard . corpus ; import shuffleguard .`; copy: `package renamed795 . renamed812 ; import renamed795 .`
- `code_pos_7`: alignment PASS; source: `package shuffleguard . corpus ; import shuffleguard .`; copy: `package renamed795 . renamed812 ; import renamed795 .`
- `code_pos_13`: alignment PASS; source: `package shuffleguard . corpus ; import shuffleguard .`; copy: `package renamed795 . renamed812 ; import renamed795 .`
- `code_pos_19`: alignment PASS; source: `package shuffleguard . corpus ; import shuffleguard .`; copy: `package renamed795 . renamed812 ; import renamed795 .`
- `code_pos_25`: alignment PASS; source: `package shuffleguard . corpus ; import shuffleguard .`; copy: `package renamed795 . renamed812 ; import renamed795 .`
- `code_pos_31`: alignment PASS; source: `package shuffleguard . corpus ; import shuffleguard .`; copy: `package renamed795 . renamed812 ; import renamed795 .`
- `code_pos_37`: alignment PASS; source: `package shuffleguard . corpus ; import shuffleguard .`; copy: `package renamed795 . renamed812 ; import renamed795 .`
- `code_pos_43`: alignment PASS; source: `package shuffleguard . corpus ; import shuffleguard .`; copy: `package renamed795 . renamed812 ; import renamed795 .`
- `code_pos_49`: alignment PASS; source: `package shuffleguard . corpus ; import shuffleguard .`; copy: `package renamed795 . renamed812 ; import renamed795 .`
- `code_pos_55`: alignment PASS; source: `package shuffleguard . corpus ; import shuffleguard .`; copy: `package renamed795 . renamed812 ; import renamed795 .`
- `code_pos_61`: alignment PASS; source: `package shuffleguard . corpus ; import shuffleguard .`; copy: `package renamed795 . renamed812 ; import renamed795 .`
- `code_pos_67`: alignment PASS; source: `package shuffleguard . corpus ; import shuffleguard .`; copy: `package renamed795 . renamed812 ; import renamed795 .`
- `code_pos_73`: alignment PASS; source: `package shuffleguard . corpus ; import shuffleguard .`; copy: `package renamed795 . renamed812 ; import renamed795 .`
- `code_pos_79`: alignment PASS; source: `package shuffleguard . corpus ; import shuffleguard .`; copy: `package renamed795 . renamed812 ; import renamed795 .`
- `code_pos_85`: alignment PASS; source: `package shuffleguard . corpus ; import shuffleguard .`; copy: `package renamed795 . renamed812 ; import renamed795 .`
- `code_pos_91`: alignment PASS; source: `package shuffleguard . corpus ; import shuffleguard .`; copy: `package renamed795 . renamed812 ; import renamed795 .`
- `code_pos_97`: alignment PASS; source: `package shuffleguard . corpus ; import shuffleguard .`; copy: `package renamed795 . renamed812 ; import renamed795 .`
- `code_pos_103`: alignment PASS; source: `package shuffleguard . corpus ; import shuffleguard .`; copy: `package renamed795 . renamed812 ; import renamed795 .`
- `code_pos_109`: alignment PASS; source: `package shuffleguard . corpus ; import shuffleguard .`; copy: `package renamed795 . renamed812 ; import renamed795 .`
- `code_pos_115`: alignment PASS; source: `package shuffleguard . corpus ; import shuffleguard .`; copy: `package renamed795 . renamed812 ; import renamed795 .`

Alignment check: **PASS**

## JUNK_ONLY (n=20)

- `code_pos_2`: alignment PASS; source: `package shuffleguard . inject ; public enum recipe`; copy: `package shuffleguard . inject ; public enum recipe`
- `code_pos_8`: alignment PASS; source: `package shuffleguard . inject ; public enum recipe`; copy: `package shuffleguard . inject ; public enum recipe`
- `code_pos_14`: alignment PASS; source: `package shuffleguard . inject ; public enum recipe`; copy: `package shuffleguard . inject ; public enum recipe`
- `code_pos_20`: alignment PASS; source: `package shuffleguard . inject ; public enum recipe`; copy: `package shuffleguard . inject ; public enum recipe`
- `code_pos_26`: alignment PASS; source: `package shuffleguard . inject ; public enum recipe`; copy: `package shuffleguard . inject ; public enum recipe`
- `code_pos_32`: alignment PASS; source: `package shuffleguard . inject ; public enum recipe`; copy: `package shuffleguard . inject ; public enum recipe`
- `code_pos_38`: alignment PASS; source: `package shuffleguard . inject ; public enum recipe`; copy: `package shuffleguard . inject ; public enum recipe`
- `code_pos_44`: alignment PASS; source: `package shuffleguard . inject ; public enum recipe`; copy: `package shuffleguard . inject ; public enum recipe`
- `code_pos_50`: alignment PASS; source: `package shuffleguard . inject ; public enum recipe`; copy: `package shuffleguard . inject ; public enum recipe`
- `code_pos_56`: alignment PASS; source: `package shuffleguard . inject ; public enum recipe`; copy: `package shuffleguard . inject ; public enum recipe`
- `code_pos_62`: alignment PASS; source: `package shuffleguard . inject ; public enum recipe`; copy: `package shuffleguard . inject ; public enum recipe`
- `code_pos_68`: alignment PASS; source: `package shuffleguard . inject ; public enum recipe`; copy: `package shuffleguard . inject ; public enum recipe`
- `code_pos_74`: alignment PASS; source: `package shuffleguard . inject ; public enum recipe`; copy: `package shuffleguard . inject ; public enum recipe`
- `code_pos_80`: alignment PASS; source: `package shuffleguard . inject ; public enum recipe`; copy: `package shuffleguard . inject ; public enum recipe`
- `code_pos_86`: alignment PASS; source: `package shuffleguard . inject ; public enum recipe`; copy: `package shuffleguard . inject ; public enum recipe`
- `code_pos_92`: alignment PASS; source: `package shuffleguard . inject ; public enum recipe`; copy: `package shuffleguard . inject ; public enum recipe`
- `code_pos_98`: alignment PASS; source: `package shuffleguard . inject ; public enum recipe`; copy: `package shuffleguard . inject ; public enum recipe`
- `code_pos_104`: alignment PASS; source: `package shuffleguard . inject ; public enum recipe`; copy: `package shuffleguard . inject ; public enum recipe`
- `code_pos_110`: alignment PASS; source: `package shuffleguard . inject ; public enum recipe`; copy: `package shuffleguard . inject ; public enum recipe`
- `code_pos_116`: alignment PASS; source: `package shuffleguard . inject ; public enum recipe`; copy: `package shuffleguard . inject ; public enum recipe`

Alignment check: **PASS**

## EASY (n=20)

- `code_pos_3`: alignment PASS; source: `package shuffleguard . core ; import java .`; copy: `changed14 ; } @ override public import java`
- `code_pos_9`: alignment PASS; source: `package shuffleguard . core ; import java .`; copy: `text } @ override public java . util`
- `code_pos_15`: alignment PASS; source: `package shuffleguard . core ; import java .`; copy: `list < > tokenize ( string input )`
- `code_pos_21`: alignment PASS; source: `package shuffleguard . core ; import java .`; copy: `list < string > ( changed9 input )`
- `code_pos_27`: alignment PASS; source: `package shuffleguard . core ; import java .`; copy: `public mode mode ( ) { return mode`
- `code_pos_33`: alignment PASS; source: `package shuffleguard . core ; import java .`; copy: `java util . list ; import java .`
- `code_pos_39`: alignment PASS; source: `package shuffleguard . core ; import java .`; copy: `( locale . root ) ; if (`
- `code_pos_45`: alignment PASS; source: `package shuffleguard . core ; import java .`; copy: `; public class texttokenizer ( locale . root`
- `code_pos_51`: alignment PASS; source: `package shuffleguard . core ; import java .`; copy: `public mode mode ( ) { return changed5`
- `code_pos_57`: alignment PASS; source: `package shuffleguard . core ; import java .`; copy: `import java . util . list ; import`
- `code_pos_63`: alignment PASS; source: `package shuffleguard . core ; import java .`; copy: `import java . util . list changed0 java`
- `code_pos_69`: alignment PASS; source: `package shuffleguard . core ; import java .`; copy: `import java changed10 util . list ; import`
- `code_pos_75`: alignment PASS; source: `package shuffleguard . core ; import java .`; copy: `list < string changed2 tokenize ( string changed16`
- `code_pos_81`: alignment PASS; source: `package shuffleguard . core ; import java .`; copy: `import java . util . list ; import`
- `code_pos_87`: alignment PASS; source: `package shuffleguard . core ; import java .`; copy: `text ; @ override public list < >`
- `code_pos_93`: alignment PASS; source: `package shuffleguard . core ; import java .`; copy: `; public class texttokenizer implements tokenizer { @`
- `code_pos_99`: alignment PASS; source: `package shuffleguard . core ; import java .`; copy: `list < string > tokenize ( string input`
- `code_pos_105`: alignment PASS; source: `package shuffleguard . core ; import java .`; copy: `package shuffleguard changed14 ; import java . util`
- `code_pos_111`: alignment PASS; source: `package shuffleguard . core ; import java .`; copy: `import java . . list ; import java`
- `code_pos_117`: alignment PASS; source: `package shuffleguard . core ; import java .`; copy: `list < string > tokenize ( input changed10`

Alignment check: **PASS**

## MEDIUM (n=20)

- `code_pos_4`: alignment PASS; source: `package shuffleguard . corpus ; import shuffleguard .`; copy: `changed12 renamed785 ( renamed865 ) changed1 ; int`
- `code_pos_10`: alignment PASS; source: `package shuffleguard . corpus ; import shuffleguard .`; copy: `) { renamed10 < however additional round (`
- `code_pos_16`: alignment PASS; source: `package shuffleguard . corpus ; import shuffleguard .`; copy: `; public changed0 renamed458 { public final changed14`
- `code_pos_22`: alignment PASS; source: `package shuffleguard . corpus ; import shuffleguard .`; copy: `) { list < appears appears ; import`
- `code_pos_28`: alignment PASS; source: `package shuffleguard . corpus ; import shuffleguard .`; copy: `collections . renamed420 ( changed15 however therefore hashset`
- `code_pos_34`: alignment PASS; source: `package shuffleguard . corpus ; import shuffleguard .`; copy: `floor n * NUM ) changed0 ) :`
- `code_pos_40`: alignment PASS; source: `package shuffleguard . corpus ; import shuffleguard .`; copy: `i60 ) ) ; this . possources =`
- `code_pos_46`: alignment PASS; source: `package shuffleguard . corpus ; import shuffleguard .`; copy: `changed6 public class renamed458 { public final renamed10`
- `code_pos_52`: alignment PASS; source: `package shuffleguard . corpus ; import shuffleguard .`; copy: `collections . renamed420 ( shuffled material material changed3`
- `code_pos_58`: alignment PASS; source: `package shuffleguard . corpus ; import shuffleguard .`; copy: `renamed933 ) ) ; this . possources =`
- `code_pos_64`: alignment PASS; source: `package shuffleguard . corpus ; import shuffleguard .`; copy: `renamed235 ( n * NUM ) ; int`
- `code_pos_70`: alignment PASS; source: `package shuffleguard . corpus ; import shuffleguard .`; copy: `. changed4 ( NUM , however however renamed933`
- `code_pos_76`: alignment PASS; source: `package shuffleguard . corpus ; import shuffleguard .`; copy: `; class changed14 { public final list <`
- `code_pos_82`: alignment PASS; source: `package shuffleguard . corpus ; import shuffleguard .`; copy: `> = NUM ? renamed198 . max i60`
- `code_pos_88`: alignment PASS; source: `package shuffleguard . corpus ; import shuffleguard .`; copy: `round ( changed9 * NUM ) ; int`
- `code_pos_94`: alignment PASS; source: `package shuffleguard . corpus ; import shuffleguard .`; copy: `. ( i60 , i80 additional additional hashset`
- `code_pos_100`: alignment PASS; source: `package shuffleguard . corpus ; import shuffleguard .`; copy: `renamed256 ( n changed15 NUM ) ) :`
- `code_pos_106`: alignment PASS; source: `package shuffleguard . corpus ; import shuffleguard .`; copy: `( renamed110 - NUM , ( changed10 math`
- `code_pos_112`: alignment PASS; source: `package shuffleguard . corpus ; import shuffleguard .`; copy: `. sublist ( changed3 , renamed995 material therefore`
- `code_pos_118`: alignment PASS; source: `package shuffleguard . corpus ; import shuffleguard .`; copy: `renamed798 > shuffled = new additional however (`

Alignment check: **PASS**

## HARD (n=20)

- `code_pos_5`: alignment PASS; source: `package shuffleguard . inject ; public enum recipe`; copy: `package renamed795 . renamed89 changed4 public enum changed6`
- `code_pos_11`: alignment PASS; source: `package shuffleguard . inject ; public enum recipe`; copy: `package renamed795 . renamed89 changed13 public enum changed1`
- `code_pos_17`: alignment PASS; source: `package shuffleguard . inject ; public enum recipe`; copy: `package changed3 . renamed89 ; public enum renamed142`
- `code_pos_23`: alignment PASS; source: `package shuffleguard . inject ; public enum recipe`; copy: `package renamed795 changed16 renamed89 ; public changed7 renamed142`
- `code_pos_29`: alignment PASS; source: `package shuffleguard . inject ; public enum recipe`; copy: `package renamed795 . renamed89 ; public enum renamed142`
- `code_pos_35`: alignment PASS; source: `package shuffleguard . inject ; public enum recipe`; copy: `changed10 renamed795 . ; enum renamed142 changed5 renamed478`
- `code_pos_41`: alignment PASS; source: `package shuffleguard . inject ; public enum recipe`; copy: `package renamed795 changed10 renamed89 ; enum renamed142 {`
- `code_pos_47`: alignment PASS; source: `package shuffleguard . inject ; public enum recipe`; copy: `renamed795 . renamed89 changed14 public enum renamed142 changed16`
- `code_pos_53`: alignment PASS; source: `package shuffleguard . inject ; public enum recipe`; copy: `package renamed795 . renamed89 ; changed13 enum renamed142`
- `code_pos_59`: alignment PASS; source: `package shuffleguard . inject ; public enum recipe`; copy: `package renamed795 . renamed89 public enum { renamed478`
- `code_pos_65`: alignment PASS; source: `package shuffleguard . inject ; public enum recipe`; copy: `package renamed795 . renamed89 ; enum renamed142 {`
- `code_pos_71`: alignment PASS; source: `package shuffleguard . inject ; public enum recipe`; copy: `package renamed795 . renamed89 ; public enum renamed142`
- `code_pos_77`: alignment PASS; source: `package shuffleguard . inject ; public enum recipe`; copy: `changed10 renamed795 changed9 renamed89 ; public enum changed12`
- `code_pos_83`: alignment PASS; source: `package shuffleguard . inject ; public enum recipe`; copy: `package renamed795 . renamed89 ; public enum renamed142`
- `code_pos_89`: alignment PASS; source: `package shuffleguard . inject ; public enum recipe`; copy: `package renamed795 . renamed89 ; public enum renamed142`
- `code_pos_95`: alignment PASS; source: `package shuffleguard . inject ; public enum recipe`; copy: `package renamed795 . renamed89 changed14 renamed142 { changed10`
- `code_pos_101`: alignment PASS; source: `package shuffleguard . inject ; public enum recipe`; copy: `package renamed795 . renamed89 ; public changed5 renamed142`
- `code_pos_107`: alignment PASS; source: `package shuffleguard . inject ; public enum recipe`; copy: `package renamed795 . renamed89 ; enum changed0 {`
- `code_pos_113`: alignment PASS; source: `package shuffleguard . inject ; public enum recipe`; copy: `package renamed795 . renamed89 ; changed15 enum renamed142`
- `code_pos_119`: alignment PASS; source: `package shuffleguard . inject ; public enum recipe`; copy: `package renamed795 changed1 renamed89 ; public enum renamed142`

Alignment check: **PASS**

Overall sampled alignment checks: **PASS**. This audit validates annotation shape/range and displays token-level diffs; it is not a semantic plagiarism review.
