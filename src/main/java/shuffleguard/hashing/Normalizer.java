package shuffleguard.hashing;

import shuffleguard.core.Tokenizer;
import java.util.*;

public class Normalizer {
    private static final Set<String> KEYWORDS=Set.of("abstract","assert","boolean","break","byte","case","catch","char","class","const","continue","default","do","double","else","enum","extends","final","finally","float","for","goto","if","implements","import","instanceof","int","interface","long","native","new","package","private","protected","public","return","short","static","strictfp","super","switch","synchronized","this","throw","throws","transient","try","void","volatile","while","true","false","null","var","record","sealed","permits","yield","module","open","opens","exports","requires","transitive","to","uses","provides","with");
    private static final Set<String> STOPWORDS=Set.of("a","an","and","are","as","at","be","by","for","from","in","is","it","of","on","or","that","the","this","to","was","were","with");
    private static final String[] OPERATORS={">>>=","<<=",">>=","...","::","->","==","!=","<=",">=","&&","||","++","--","+=","-=","*=","/=","%=","<<",">>>",">>","&=","|=","^="};

    public List<String> normalize(String input,Tokenizer.Mode mode,NormalizationOptions options){
        if(input==null||input.isEmpty())return List.of();
        return mode==Tokenizer.Mode.CODE?normalizeCode(input,options):normalizeText(input,options);
    }

    public List<String> normalizeTokens(List<String> input,Tokenizer.Mode mode,NormalizationOptions options){
        List<String> out=new ArrayList<>();
        for(String token:input){
            String value=token;
            if(mode==Tokenizer.Mode.CODE){
                if(options.mapIdentifiers()&&!value.equals("NUM")&&!value.equals("STR")&&isIdentifier(value)&&!KEYWORDS.contains(value))value="ID";
                if(options.collapseLiterals()&&value.startsWith("NUM:"))value="NUM";
                if(options.collapseLiterals()&&value.startsWith("STR:"))value="STR";
                if(options.stripCommentsWhitespace()&&(value.equals("WS")||value.startsWith("COMMENT:")))continue;
            }else{
                if(options.lowercaseText())value=value.toLowerCase(Locale.ROOT);
                if(options.stripPunctuation())value=stripPunctuation(value);
                if(value.isEmpty())continue;
                if(options.removeStopwords()&&STOPWORDS.contains(value))continue;
            }
            out.add(value);
        }
        return List.copyOf(out);
    }

    private List<String> normalizeText(String input,NormalizationOptions o){
        List<String> out=new ArrayList<>();
        for(String raw:input.split("\\s+")){
            String value=o.lowercaseText()?raw.toLowerCase(Locale.ROOT):raw;
            if(o.stripPunctuation())value=stripPunctuation(value);
            if(value.isEmpty()||o.removeStopwords()&&STOPWORDS.contains(value))continue;
            out.add(value);
        }
        return List.copyOf(out);
    }

    private List<String> normalizeCode(String s,NormalizationOptions o){
        List<String> out=new ArrayList<>();int i=0,n=s.length();
        while(i<n){char c=s.charAt(i);
            if(Character.isWhitespace(c)){if(!o.stripCommentsWhitespace())out.add("WS");i++;continue;}
            if(c=='/'&&i+1<n&&s.charAt(i+1)=='/'){
                int start=i;i+=2;while(i<n&&s.charAt(i)!='\n')i++;
                if(!o.stripCommentsWhitespace())out.add("COMMENT:"+s.substring(start,i));continue;
            }
            if(c=='/'&&i+1<n&&s.charAt(i+1)=='*'){
                int start=i;i+=2;while(i+1<n&&!(s.charAt(i)=='*'&&s.charAt(i+1)=='/'))i++;if(i+1<n)i+=2;
                if(!o.stripCommentsWhitespace())out.add("COMMENT:"+s.substring(start,i));continue;
            }
            if(Character.isJavaIdentifierStart(c)){
                int start=i++;while(i<n&&Character.isJavaIdentifierPart(s.charAt(i)))i++;
                String id=s.substring(start,i);out.add(KEYWORDS.contains(id)?id:o.mapIdentifiers()?"ID":id);continue;
            }
            if(Character.isDigit(c)){
                int start=i++;while(i<n&&(Character.isLetterOrDigit(s.charAt(i))||s.charAt(i)=='.'||s.charAt(i)=='_'))i++;
                out.add(o.collapseLiterals()?"NUM":"NUM:"+s.substring(start,i));continue;
            }
            if(c=='"'||c=='\''){
                char quote=c;int start=i++;while(i<n){char z=s.charAt(i++);if(z=='\\'&&i<n){i++;continue;}if(z==quote)break;}
                out.add(o.collapseLiterals()?"STR":"STR:"+s.substring(start,i));continue;
            }
            String op=null;for(String candidate:OPERATORS)if(s.startsWith(candidate,i)){op=candidate;break;}
            if(op!=null){out.add(op);i+=op.length();}else{out.add(String.valueOf(c));i++;}
        }
        return List.copyOf(out);
    }

    private boolean isIdentifier(String token){return !token.isEmpty()&&Character.isJavaIdentifierStart(token.charAt(0))&&token.chars().allMatch(Character::isJavaIdentifierPart);}
    private String stripPunctuation(String token){return token.replaceAll("[^\\p{L}\\p{N}_]","");}
}
