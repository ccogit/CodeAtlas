import com.sun.source.tree.*;
import com.sun.source.util.*;
import javax.lang.model.element.*;
import javax.tools.*;
import java.util.*;
import java.nio.file.*;
import java.io.*;
import java.util.regex.*;

/** Source front end. Emits tab-separated, escaped records on stdout. */
class Atlas {
    static Path root;
    static final Set<String> conversions=new HashSet<>();
    static Trees trees;
    static CompilationUnitTree unit;
    static final Map<Tree,Element> symbols = new IdentityHashMap<>();
    static final Map<Element,MethodTree> methods = new LinkedHashMap<>();
    static final Map<Element,CompilationUnitTree> units = new HashMap<>();
    static final Map<Element,String> ids = new HashMap<>();
    static final Map<String,String> columns = new HashMap<>();
    static final Map<String,List<String>> fields = new LinkedHashMap<>();
    static final Map<String,String> json = new HashMap<>();
    static final Set<Element> called = new HashSet<>(), visited = new HashSet<>();
    static final Set<String> seen = new HashSet<>();

    static void emit(String... parts) {
        StringJoiner line = new StringJoiner("\t");
        for (String p: parts) line.add(p.replace("\\","\\\\").replace("\n","\\n").replace("\r","\\r").replace("\t","\\t"));
        System.out.println(line);
    }
    static String file() {
        return root.relativize(Path.of(unit.getSourceFile().toUri())).toString().replace('\\','/');
    }
    static String module() {
        Path p = Path.of(unit.getSourceFile().toUri()).getParent();
        while (!p.equals(root)) {
            for(String name: List.of("pom.xml","build.gradle","build.gradle.kts"))
                if(Files.exists(p.resolve(name))) return root.relativize(p).toString().replace('\\','/');
            p=p.getParent();
        }
        return ".";
    }
    static long pos(Tree t) { return trees.getSourcePositions().getStartPosition(unit,t); }
    static String loc(Tree t) {
        long p=pos(t);
        return file()+":"+(p<0?0:unit.getLineMap().getLineNumber(p));
    }
    static String node(String id,String kind,String label,String field,String at) {
        if(seen.add(id)) emit("N",id,kind,label,field,at);
        return id;
    }
    static void edge(String a,String b,String kind,String at) {
        if(a!=null && b!=null && !a.equals(b)) emit("E",a,b,kind,at);
    }
    static String annotation(ModifiersTree mods,String type,String key) {
        for(var a:mods.getAnnotations()) {
            if(!a.getAnnotationType().toString().matches("(.*\\.)?"+type)) continue;
            for(var arg:a.getArguments()) {
                ExpressionTree v=arg;
                if(arg instanceof AssignmentTree as) {
                    if(!as.getVariable().toString().equals(key)) continue;
                    v=as.getExpression();
                }
                if(v instanceof LiteralTree l && l.getValue() instanceof String s) return s;
            }
            return "";
        }
        return null;
    }
    static String name(ModifiersTree m,String type,String key,String fallback) {
        String x=annotation(m,type,key);
        return x==null||x.isBlank()?fallback:x;
    }
    static class Index extends TreePathScanner<Void,Void> {
        String mod,owner,table;
        @Override public Void scan(Tree t,Void v) {
            if(t!=null && getCurrentPath()!=null &&
                (t instanceof ExpressionTree || t instanceof VariableTree || t instanceof MethodTree || t instanceof ClassTree)) {
                Element e=trees.getElement(new TreePath(getCurrentPath(),t));
                if(e!=null) symbols.put(t,e);
            }
            return super.scan(t,v);
        }
        @Override public Void visitClass(ClassTree t,Void v) {
            String prev=owner,old=table;
            Element e=symbols.get(t);
            if(!(e instanceof TypeElement te)) return null;
            owner=mod+":"+te.getQualifiedName();
            if(te.getQualifiedName().length()==0) owner+="@"+pos(t);
            ids.put(e,owner);
            node(owner,"class",te.getSimpleName().toString(),"",loc(t));
            edge(mod,owner,"DECLARES",loc(t));
            table=annotation(t.getModifiers(),"Table","name");
            super.visitClass(t,v);
            owner=prev; table=old;
            return null;
        }
        @Override public Void visitVariable(VariableTree t,Void v) {
            Element e=symbols.get(t);
            if(e!=null && e.getKind().isField()) {
                String f=owner+"#"+t.getName();
                ids.put(e,f);
                fields.computeIfAbsent(owner,k->new ArrayList<>()).add(f);
                json.put(f,name(t.getModifiers(),"JsonProperty","value",t.getName().toString()));
                if(table!=null && !table.isBlank() && annotation(t.getModifiers(),"Transient","value")==null &&
                   !e.getModifiers().contains(Modifier.STATIC) && !e.getModifiers().contains(Modifier.TRANSIENT)) {
                    String col=annotation(t.getModifiers(),"Column","name");
                    if(col!=null&&!col.isBlank()) columns.put(f,table+"."+col);
                }
                node(f,"field",t.getName().toString(),f,loc(t));
                edge(owner,f,"DECLARES",loc(t));
            }
            return super.visitVariable(t,v);
        }
        @Override public Void visitMethod(MethodTree t,Void v) {
            Element e=symbols.get(t);
            if(e==null) return null;
            String id=owner+"#"+e;
            ids.put(e,id); units.put(e,unit);
            if(t.getBody()!=null) methods.put(e,t);
            node(id,"method",e.toString(),"",loc(t));
            edge(owner,id,"DECLARES",loc(t));
            return super.visitMethod(t,v);
        }
    }
    static String owner(Element e) {return ids.get(e.getEnclosingElement());}
    static void dependencies() {
        for(var entry:methods.entrySet()) {
            Element caller=entry.getKey();
            unit=units.get(caller);
            new TreeScanner<Void,Void>() {
                @Override public Void scan(Tree t,Void v) {
                    Element e=symbols.get(t);
                    if(e!=null && ids.containsKey(e)) {
                        if(t instanceof MethodInvocationTree || t instanceof NewClassTree) {
                            called.add(e); edge(ids.get(caller),ids.get(e),"CALLS",loc(t));
                        }
                        String target=e instanceof TypeElement ? ids.get(e):owner(e);
                        if(target!=null && !target.equals(owner(caller))) {
                            edge(owner(caller),target,"DEPENDS_ON",loc(t));
                            edge(owner(caller).split(":")[0],target.split(":")[0],"MODULE",loc(t));
                        }
                    }
                    return super.scan(t,v);
                }
            }.scan(entry.getValue(),null);
        }
    }
    record Value(String id,String obj) {}
    static String compact(String id) {
        return UUID.nameUUIDFromBytes(id.getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();
    }
    static final Value EMPTY=new Value(null,"");
    static final Set<Element> stack=new LinkedHashSet<>();
    static int budget;
    static class Flow {
        Map<Element,Value> vars=new HashMap<>();
        Map<String,Value> heap;
        String ctx,self;
        Value returned=EMPTY;
        boolean stopped;
        Flow(String ctx,String self,Map<String,Value> heap) {
            this.ctx=ctx; this.self=self; this.heap=heap;
        }
        Value step(Tree t,String kind,String label,String field,Value... values) {
            String id=node(ctx+"@"+pos(t)+"/"+kind+"/"+compact(label).substring(0,12),kind,
                label.startsWith("Alternative ")? "Alternative" : label,field,loc(t));
            for(Value v:values) edge(v.id,id,kind,loc(t));
            return new Value(id,values.length==1?values[0].obj:id);
        }
        Value invoke(Element e,Value receiver,List<Value> args) {
            var m=methods.get(e);
            var prev=unit;
            unit=units.get(e);
            stack.add(e); visited.add(e);
            int i=0;
            for(VariableTree p:m.getParameters()) {
                Value arg=i<args.size()?args.get(i):EMPTY;
                Value value=step(p,"PARAM",p.getName().toString(),"",arg);
                if(value.obj.isEmpty()) value=new Value(value.id,value.id);
                vars.put(symbols.get(p),value);
                if(annotation(p.getModifiers(),"RequestBody","value")!=null) {
                    Element type=symbols.get(p.getType());
                    for(String f:fields.getOrDefault(ids.get(type),List.of())) {
                        Value source=step(p,"HTTP","JSON · "+json.get(f),f);
                        heap.put(value.obj+"|"+f,source);
                    }
                }
                i++;
            }
            statement(m.getBody());
            stack.remove(e); unit=prev;
            return returned;
        }
        Value read(Tree t,String obj,String f) {
            Value v=heap.getOrDefault(obj+"|"+f,EMPTY);
            Value r=step(t,"READ",f.substring(f.indexOf('#')+1),f,v);
            return new Value(r.id,v.obj.isEmpty()?obj+"."+f:v.obj);
        }
        Value assign(Tree t,ExpressionTree lhs,Value v) {
            Element e=symbols.get(lhs);
            if(e==null) return v;
            if(e.getKind().isField() && ids.containsKey(e)) {
                String obj=lhs instanceof MemberSelectTree s?expr(s.getExpression()).obj:self;
                Value w=step(t,"WRITE",e.getSimpleName().toString(),ids.get(e),v);
                heap.put(obj+"|"+ids.get(e),w);
                return w;
            }
            Value a=step(t,"ASSIGN",e.getSimpleName().toString(),"",v);
            vars.put(e,a); return a;
        }
        Value call(Tree t,Value recv,List<? extends ExpressionTree> params) {
            List<Value> args=new ArrayList<>();
            for(var p:params) args.add(expr(p));
            Element e=symbols.get(t);
            String n=e==null?"?":e.getSimpleName().toString();
            if(e!=null && t instanceof NewClassTree && e.getEnclosingElement() instanceof TypeElement te &&
               te.getKind()==ElementKind.RECORD && args.size()==te.getRecordComponents().size()) {
                for(int i=0;i<args.size();i++) {
                    String part=te.getRecordComponents().get(i).getSimpleName().toString();
                    String f=owner(e)+"#"+part;
                    heap.put(recv.obj+"|"+f,step(t,"WRITE",part,f,args.get(i)));
                }
                return recv;
            }
            if(e!=null && methods.containsKey(e) && !stack.contains(e) && stack.size()<14 && --budget>0) {
                Flow child=new Flow(compact(ctx+">"+pos(t))+">"+ids.get(e),recv.obj,heap);
                Value out=child.invoke(e,recv,args);
                heap=child.heap;
                return out.id==null?EMPTY:step(t,"RETURN",n+"()", "",out);
            }
            String type=e==null?"":String.valueOf(e.getEnclosingElement());
            if(e!=null && e.getEnclosingElement().getKind()==ElementKind.RECORD &&
               fields.getOrDefault(owner(e),List.of()).contains(owner(e)+"#"+n) && args.isEmpty())
                return read(t,recv.obj,owner(e)+"#"+n);
            if(n.equals("save") && args.size()==1 && (type.endsWith("Repository") || type.contains("CrudRepository"))) {
                boolean matched=false;
                String obj=args.get(0).obj;
                for(var field:columns.entrySet()) {
                    Value val=heap.get(obj+"|"+field.getKey());
                    if(val!=null) {
                        step(t,"DB",field.getValue(),field.getKey(),val);
                        matched=true;
                    }
                }
                if(matched) return args.get(0);
            }
            if(type.endsWith("Audit") && n.equals("write"))
                return step(t,"AUDIT","Audit.write","",args.toArray(Value[]::new));
            if(conversions.contains(type+"#"+n)){
                args.add(recv); return step(t,"TRANSFORM",n+"()","",args.toArray(Value[]::new));
            }
            if(n.equals("super") || (type.equals("java.lang.Object") || type.equals("java.lang.Record")) && n.equals("<init>")) return EMPTY;
            {
                args.add(recv);
                step(t,"UNKNOWN",type+"."+n,"",args.toArray(Value[]::new));
                emit("D",loc(t),"Unaufgelöst: "+type+"."+n);
            }
            return EMPTY;
        }
        Value expr(ExpressionTree t) {
            if(t==null) return EMPTY;
            Element e=symbols.get(t);
            if(t instanceof ParenthesizedTree p) return expr(p.getExpression());
            if(t instanceof TypeCastTree p) return expr(p.getExpression());
            if(t instanceof AssignmentTree a) return assign(t,a.getVariable(),expr(a.getExpression()));
            if(t instanceof CompoundAssignmentTree a) return assign(t,a.getVariable(),step(t,"TRANSFORM",t.getKind().name(),"",expr(a.getVariable()),expr(a.getExpression())));
            if(t instanceof BinaryTree b) return step(t,"TRANSFORM",t.getKind().name(),"",expr(b.getLeftOperand()),expr(b.getRightOperand()));
            if(t instanceof ConditionalExpressionTree c) {
                expr(c.getCondition());
                var before=new HashMap<>(vars);
                var old=new HashMap<>(heap);
                Value x=expr(c.getTrueExpression());
                var yes=vars; var yesHeap=heap;
                vars=before; heap=old;
                Value y=expr(c.getFalseExpression());
                vars=merge(t,yes,vars); heap=merge(t,yesHeap,heap);
                return step(t,"POSSIBLE","?:","",x,y);
            }
            if(t instanceof SwitchExpressionTree choice) {
                List<Value> sources=new ArrayList<>();
                sources.add(expr(choice.getExpression()));
                for(CaseTree arm:choice.getCases()) {
                    if(arm.getBody() instanceof ExpressionTree x) {
                        var savedVars=new HashMap<>(vars);
                        var savedHeap=new HashMap<>(heap);
                        sources.add(expr(x));
                        vars=savedVars; heap=savedHeap;
                    } else if(!(arm.getBody() instanceof ThrowTree)) {
                        emit("D",loc(arm),"Switch-Block nicht modelliert");
                    }
                }
                return step(t,"SELECT","switch","",sources.toArray(Value[]::new));
            }
            if(t instanceof NewClassTree c) {
                if(e!=null && conversions.contains(e.getEnclosingElement()+"#<init>")) {
                    return step(t,"TRANSFORM",c.getIdentifier().toString(),"",
                            c.getArguments().stream().map(this::expr).toArray(Value[]::new));
                }
                Value obj=step(t,"NEW",c.getIdentifier().toString(),"");
                call(t,obj,c.getArguments()); return obj;
            }
            if(t instanceof MethodInvocationTree c) {
                Value recv=c.getMethodSelect() instanceof MemberSelectTree s?expr(s.getExpression()):new Value(null,self);
                return call(t,recv,c.getArguments());
            }
            if(t instanceof IdentifierTree i && i.getName().contentEquals("this")) return new Value(null,self);
            if(e!=null && e.getKind().isField() && ids.containsKey(e))
                return read(t,t instanceof MemberSelectTree s?expr(s.getExpression()).obj:self,ids.get(e));
            if(t instanceof LiteralTree) return step(t,"CONST","Konstante","");
            if(t instanceof UnaryTree u) return step(t,"TRANSFORM",t.getKind().name(),"",expr(u.getExpression()));
            if(!(t instanceof IdentifierTree || t instanceof MemberSelectTree)) emit("D",loc(t),"Ausdruck ausgelassen: "+t.getKind());
            return vars.getOrDefault(e,EMPTY);
        }
        <K> Map<K,Value> merge(Tree t,Map<K,Value> a,Map<K,Value> b) {
            Map<K,Value> out=new HashMap<>();
            Set<K> keys=new HashSet<>(a.keySet());
            keys.addAll(b.keySet());
            for(var k:keys) {
                Value x=a.getOrDefault(k,EMPTY),y=b.getOrDefault(k,EMPTY);
                String key=k instanceof Element el ? el.toString():String.valueOf(k);
                out.put(k,x.equals(y)?x:step(t,"POSSIBLE","Alternative "+key,"",x,y));
            }
            return out;
        }
        void branch(Tree t,StatementTree yes,StatementTree no) {
            var before=new HashMap<>(vars); var oldHeap=new HashMap<>(heap);
            statement(yes);
            var a=vars; var h=heap; boolean ended=stopped;
            vars=before; heap=oldHeap; stopped=false;
            statement(no);
            if(!ended) {
                vars=stopped?a:merge(t,a,vars); heap=stopped?h:merge(t,h,heap);
                stopped=false;
            }
        }
        void statement(StatementTree t) {
            if(t==null||stopped) return;
            if(t instanceof BlockTree b) { for(var s:b.getStatements()) statement(s); }
            else if(t instanceof VariableTree v) {
                Value x=expr(v.getInitializer());
                vars.put(symbols.get(v),step(t,"ASSIGN",v.getName().toString(),"",x));
            } else if(t instanceof ExpressionStatementTree s) expr(s.getExpression());
            else if(t instanceof ReturnTree r) {
                Value x=expr(r.getExpression());
                if(x.id!=null) returned=returned.id==null?x:step(t,"POSSIBLE","Rückgaben","",returned,x);
                stopped=true;
            } else if(t instanceof IfTree i) {
                ExpressionTree test=i.getCondition();
                while(test instanceof ParenthesizedTree p) test=p.getExpression();
                String note="Bedingung: Pfade statisch betrachtet";
                if(test instanceof BinaryTree b && b.getRightOperand().getKind()==Tree.Kind.NULL_LITERAL &&
                   b.getLeftOperand() instanceof IdentifierTree id && i.getThenStatement() instanceof ReturnTree) {
                    note="Bedingung: Rückkehr bei "+id.getName()+
                        (b.getKind()==Tree.Kind.EQUAL_TO?" == null":" != null");
                    step(t,"GUARD",note.substring(11),"",expr(id));
                } else expr(test);
                emit("D",loc(t),note);
                branch(t,i.getThenStatement(),i.getElseStatement());
            } else if(t instanceof ThrowTree) stopped=true;
            else if(t instanceof ForLoopTree loop) {
                emit("D",loc(t),"For-Schleife: höchstens ein Durchlauf");
                for(var init:loop.getInitializer()) statement(init);
                expr(loop.getCondition());
                branch(t,loop.getStatement(),null);
            } else if(t instanceof EnhancedForLoopTree loop) {
                emit("D",loc(t),"Iteration: approximiert");
                vars.put(symbols.get(loop.getVariable()),step(t,"POSSIBLE","Element","",expr(loop.getExpression())));
                branch(t,loop.getStatement(),null);
            } else if(t instanceof TryTree tr) {
                emit("D",loc(t),"Nur regulärer try-Pfad, ohne Ausnahmebehandlung");
                statement(tr.getBlock());
                statement(tr.getFinallyBlock());
            } else if(t instanceof WhileLoopTree w) {
                emit("D",loc(t),"Schleife: ein Durchlauf");
                branch(t,w.getStatement(),null);
            } else emit("D",loc(t),"Anweisung ausgelassen: "+t.getKind());
        }
    }
    public static void main(String[] args) throws Exception {
        for(String rule: Files.readAllLines(Path.of(args[3]))) {
            String[] parts=rule.split(" ");
            for(int i=1;i<parts.length;i++) conversions.add(parts[0]+"#"+parts[i]);
        }
        root=Path.of(args[0]).toAbsolutePath().normalize();
        JavaCompiler compiler=ToolProvider.getSystemJavaCompiler();
        try(var fm=compiler.getStandardFileManager(null,Locale.ROOT,java.nio.charset.StandardCharsets.UTF_8)) {
            var files=fm.getJavaFileObjectsFromStrings(Files.readAllLines(Path.of(args[1])));
            var task=(JavacTask)compiler.getTask(null,fm,d->{
                if(d.getKind()==Diagnostic.Kind.ERROR) emit("D",d.getSource()==null?"":root.relativize(Path.of(d.getSource().toUri()))+":"+d.getLineNumber(),d.getCode());
            },List.of("-proc:none","-implicit:none","-classpath",args[2]),null,files);
            var parsed=task.parse();
            task.analyze();
            trees=Trees.instance(task);
            for(var u:parsed) {
                unit=u;
                Index index=new Index();
                index.mod=module();
                node(index.mod,"module",index.mod,"",file());
                index.scan(u,null);
            }
            dependencies();
            for(int pass=0;pass<2;pass++) for(var e:methods.keySet()) {
                if(visited.contains(e)||pass==0 && called.contains(e)) continue;
                budget=300;
                new Flow(ids.get(e),ids.get(e)+"/this",new HashMap<>()).invoke(e,EMPTY,List.of());
            }
        }
    }
}
