package com.dillushop.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class MainActivity extends Activity {
    private static final int NAVY=Color.rgb(23,42,99), BLUE=Color.rgb(39,89,201),
            LIME=Color.rgb(225,237,98), BG=Color.rgb(244,245,249),
            INK=Color.rgb(23,36,56), MUTED=Color.rgb(102,116,139),
            WHITE=Color.WHITE, BORDER=Color.rgb(223,228,238);
    private static final String[] STORES={"All","Flipkart","Meesho"};
    private static final String[] CATEGORIES={"All","Electronics","Bags","Home","Study"};
    private static final String PREFS="dillu-shop-local", FAVOURITES="favourites";
    private final ArrayList<Product> products=new ArrayList<>();
    private final HashSet<String> favourites=new HashSet<>();
    private String store="All", category="All", term="";
    private boolean savedOnly=false, catalogError=false;
    private SharedPreferences prefs;
    private LinearLayout grid, storeRow, categoryRow;
    private TextView results, catalogueTitle;
    private Button savedButton;
    private EditText search;
    private ScrollView scroll;

    private static final class Product {
        final String id,name,store,category,icon,description,url;
        Product(JSONObject j) throws Exception {
            id=j.getString("id");name=j.getString("name");store=j.getString("store");
            category=j.getString("category");icon=j.getString("icon");
            description=j.getString("description");url=j.getString("url");
        }
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs=getSharedPreferences(PREFS,MODE_PRIVATE);
        Set<String> saved=prefs.getStringSet(FAVOURITES,new HashSet<>());
        if(saved!=null) favourites.addAll(saved);
        readCatalogue();
        if(state!=null) {
            store=state.getString("store","All");
            category=state.getString("category","All");
            term=state.getString("term","");
            savedOnly=state.getBoolean("savedOnly");
        }
        createUi();
        render();
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        out.putString("store",store); out.putString("category",category);
        out.putString("term",term); out.putBoolean("savedOnly",savedOnly);
        super.onSaveInstanceState(out);
    }

    private int dp(float value) { return Math.round(value*getResources().getDisplayMetrics().density); }
    private LinearLayout column() {
        LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }
    private LinearLayout row() {
        LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);return l;
    }
    private GradientDrawable shape(int colour, int radius, int stroke) {
        GradientDrawable bg=new GradientDrawable();
        bg.setColor(colour);bg.setCornerRadius(dp(radius));
        if(stroke!=0)bg.setStroke(dp(1),stroke);
        return bg;
    }
    private RippleDrawable ripple(int colour,int radius,int stroke) {
        return new RippleDrawable(ColorStateList.valueOf(0x22000000),shape(colour,radius,stroke),null);
    }
    private TextView text(String value,float size,int colour,boolean bold) {
        TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(colour);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        return t;
    }
    private Button button(String label,int foreground,int background,int border,Runnable click) {
        Button b=new Button(this);b.setText(label);b.setTextSize(13);b.setAllCaps(false);
        b.setTextColor(foreground);b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        b.setMinHeight(dp(48));b.setMinimumHeight(dp(48));b.setMinWidth(0);b.setMinimumWidth(0);
        b.setPadding(dp(12),dp(6),dp(12),dp(6));b.setBackground(ripple(background,12,border));
        b.setOnClickListener(v->click.run());return b;
    }
    private void addGap(LinearLayout parent,int height) {
        View v=new View(this);parent.addView(v,new LinearLayout.LayoutParams(1,dp(height)));
    }
    private void pad(View v,int left,int top,int right,int bottom) {
        v.setPadding(dp(left),dp(top),dp(right),dp(bottom));
    }

    private void readCatalogue() {
        try(InputStream stream=getAssets().open("catalog.json");
            ByteArrayOutputStream bytes=new ByteArrayOutputStream()) {
            byte[] chunk=new byte[4096];int n;
            while((n=stream.read(chunk))!=-1)bytes.write(chunk,0,n);
            JSONArray array=new JSONArray(bytes.toString("UTF-8"));
            HashSet<String> ids=new HashSet<>();
            for(int i=0;i<array.length();i++) {
                Product p=new Product(array.getJSONObject(i));
                if(isApprovedUrl(p.store,p.url)&&ids.add(p.id))products.add(p);
            }
            favourites.retainAll(ids);
        } catch(Exception error) { catalogError=true;products.clear(); }
    }

    /** Only direct HTTPS product pages on the intended marketplaces are allowed. */
    private boolean isApprovedUrl(String merchant,String value) {
        try {
            Uri u=Uri.parse(value);
            String host=u.getHost(),path=u.getPath();
            if(!"https".equalsIgnoreCase(u.getScheme())||host==null||
               u.getUserInfo()!=null||(u.getPort()!=-1&&u.getPort()!=443)||
               path==null||!path.contains("/p/"))return false;
            return ("Flipkart".equals(merchant)&&
                    ("www.flipkart.com".equals(host)||"1.www.flipkart.com".equals(host)))||
                    ("Meesho".equals(merchant)&&"www.meesho.com".equals(host));
        } catch(Exception e) { return false; }
    }

    private void openSeller(Product p) {
        if(!isApprovedUrl(p.store,p.url)){
            Toast.makeText(this,"Invalid product link",Toast.LENGTH_SHORT).show();return;
        }
        Intent intent=new Intent(Intent.ACTION_VIEW,Uri.parse(p.url));
        intent.addCategory(Intent.CATEGORY_BROWSABLE);
        try {startActivity(intent);}
        catch(ActivityNotFoundException ex){
            Toast.makeText(this,"No browser available to open this product",Toast.LENGTH_LONG).show();
        }
    }

    private void createUi() {
        LinearLayout root=column();root.setBackgroundColor(BG);
        setContentView(root);
        // API 35+ edge-to-edge layouts need to respect system-bar and cutout insets.
        root.setOnApplyWindowInsetsListener((view,insets)->{
            if(Build.VERSION.SDK_INT>=30) {
                android.graphics.Insets i=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
                view.setPadding(i.left,i.top,i.right,i.bottom);
            }
            return insets;
        });
        root.requestApplyInsets();

        LinearLayout header=column();header.setBackgroundColor(NAVY);pad(header,16,12,16,12);
        LinearLayout titleRow=row();
        ImageView logo=new ImageView(this);logo.setImageResource(R.drawable.dillu_icon);
        logo.setContentDescription(null);logo.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        titleRow.addView(logo,new LinearLayout.LayoutParams(dp(42),dp(42)));
        LinearLayout brand=column();pad(brand,9,0,4,0);
        brand.addView(text("DILLU SHOP",22,WHITE,true));
        brand.addView(text("Discover more",11,Color.rgb(199,209,249),false));
        titleRow.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
        savedButton=button("♡ Saved",NAVY,LIME,0,()->{
            savedOnly=!savedOnly;store="All";category="All";
            if(search!=null)search.setText("");
            term="";render();
        });
        titleRow.addView(savedButton,new LinearLayout.LayoutParams(-2,-2));
        header.addView(titleRow);addGap(header,10);
        search=new EditText(this);search.setSingleLine(true);search.setTextSize(14);
        search.setTextColor(INK);search.setHintTextColor(MUTED);
        search.setHint("Search products, brands, categories…");
        search.setContentDescription("Search catalog");search.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        search.setBackground(shape(WHITE,13,0));pad(search,13,8,13,8);search.setText(term);
        header.addView(search,new LinearLayout.LayoutParams(-1,dp(49)));
        root.addView(header,new LinearLayout.LayoutParams(-1,-2));

        scroll=new ScrollView(this);scroll.setFillViewport(true);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout content=column();pad(content,12,14,12,18);
        scroll.addView(content,new ScrollView.LayoutParams(-1,-2));

        LinearLayout hero=column();hero.setBackground(shape(NAVY,22,0));pad(hero,19,19,19,19);
        hero.addView(text("Two stores. One place to discover.",12,LIME,true));addGap(hero,6);
        hero.addView(text("Find what you love.",31,WHITE,true));addGap(hero,6);
        hero.addView(text("Explore Flipkart and Meesho products, then shop on the original seller's website.",14,Color.rgb(220,230,255),false));
        content.addView(hero);addGap(content,20);

        content.addView(text("Shop by store",19,INK,true));addGap(content,7);
        storeRow=row();content.addView(horizontal(storeRow));addGap(content,15);
        content.addView(text("Categories",19,INK,true));addGap(content,7);
        categoryRow=row();content.addView(horizontal(categoryRow));addGap(content,17);
        catalogueTitle=text("Discover products",21,INK,true);content.addView(catalogueTitle);
        results=text("",13,MUTED,false);content.addView(results);addGap(content,10);
        grid=column();content.addView(grid,new LinearLayout.LayoutParams(-1,-2));
        addGap(content,17);
        content.addView(text("Prices, stock, photos and delivery are provided on the seller’s website. Category icons are illustrative. Catalog sourced on 20 Dec 2026.",12,MUTED,false));
        addGap(content,14);
        Button about=button("About & privacy",BLUE,WHITE,BORDER,this::showAbout);
        content.addView(about,new LinearLayout.LayoutParams(-1,-2));
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s,int a,int c,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){
                term=s.toString();render();
            }
            public void afterTextChanged(Editable e){}
        });
    }

    private HorizontalScrollView horizontal(LinearLayout items) {
        HorizontalScrollView h=new HorizontalScrollView(this);h.setHorizontalScrollBarEnabled(false);
        h.addView(items,new HorizontalScrollView.LayoutParams(-2,-2));
        return h;
    }

    private void chips(LinearLayout target,String[] values,String current,boolean isStore) {
        target.removeAllViews();
        for(String value:values) {
            boolean selected=value.equals(current);
            String label=isStore&&value.equals("All")?"All stores":value;
            Button chip=button(label,selected?WHITE:INK,selected?NAVY:WHITE,selected?0:BORDER,()->{
                if(isStore)store=value;else category=value;
                render();
            });
            chip.setSelected(selected);
            chip.setContentDescription(label+(selected?", selected":""));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);
            lp.setMargins(0,0,dp(7),0);target.addView(chip,lp);
        }
    }

    private List<Product> filtered() {
        ArrayList<Product> output=new ArrayList<>();
        String keyword=term.trim().toLowerCase(Locale.ROOT);
        for(Product p:products) {
            if(savedOnly&&!favourites.contains(p.id))continue;
            if(!"All".equals(store)&&!store.equals(p.store))continue;
            if(!"All".equals(category)&&!category.equals(p.category))continue;
            String words=(p.name+" "+p.description+" "+p.store+" "+p.category).toLowerCase(Locale.ROOT);
            if(words.contains(keyword))output.add(p);
        }
        return output;
    }

    private void render() {
        if(grid==null)return;
        chips(storeRow,STORES,store,true);chips(categoryRow,CATEGORIES,category,false);
        savedButton.setText((savedOnly?"♥":"♡")+" Saved "+favourites.size());
        savedButton.setContentDescription(favourites.size()+" saved products"+(savedOnly?", selected":""));
        savedButton.setSelected(savedOnly);
        catalogueTitle.setText(savedOnly?"Saved products":"Discover products");
        List<Product> items=filtered();
        results.setText(items.size()+(items.size()==1?" product":" products"));
        grid.removeAllViews();

        if(items.isEmpty()) {
            String message=catalogError?"The catalogue could not be opened.":
                savedOnly&&favourites.isEmpty()?"Tap a heart to save products for later.":"No matching products. Try clearing the filters.";
            TextView empty=text(message,15,MUTED,false);
            empty.setGravity(Gravity.CENTER);pad(empty,16,24,16,24);grid.addView(empty);
            grid.addView(button("Explore all products",WHITE,NAVY,0,()->{
                savedOnly=false;store="All";category="All";term="";search.setText("");render();
            }));
            return;
        }

        int width=getResources().getConfiguration().screenWidthDp;
        int columns=width>=720?4:width>=520?3:width<340?1:2;
        for(int index=0;index<items.size();index+=columns) {
            LinearLayout cards=row();cards.setGravity(Gravity.TOP);
            LinearLayout.LayoutParams line=new LinearLayout.LayoutParams(-1,-2);
            line.bottomMargin=dp(10);grid.addView(cards,line);
            for(int c=0;c<columns;c++){
                int pos=index+c;LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);
                lp.setMargins(c==0?0:dp(5),0,c==columns-1?0:dp(5),0);
                if(pos<items.size())cards.addView(card(items.get(pos)),lp);
                else cards.addView(new View(this),lp);
            }
        }
    }

    private View card(Product p) {
        LinearLayout container=column();container.setBackground(shape(WHITE,17,BORDER));pad(container,8,8,8,8);
        FrameLayout visual=new FrameLayout(this);
        int colour=switch(p.category) {
            case "Electronics" -> Color.rgb(230,236,255);
            case "Bags" -> Color.rgb(247,237,223);
            case "Home" -> Color.rgb(236,241,223);
            default -> Color.rgb(243,233,249);
        };
        visual.setBackground(ripple(colour,12,0));
        TextView symbol=text(p.icon,48,INK,false);symbol.setGravity(Gravity.CENTER);
        visual.addView(symbol,new FrameLayout.LayoutParams(-1,-1));
        TextView iconLabel=text("Category icon",10,MUTED,false);iconLabel.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams cap=new FrameLayout.LayoutParams(-1,dp(20),Gravity.BOTTOM);
        visual.addView(iconLabel,cap);
        visual.setOnClickListener(v->showDetail(p));visual.setFocusable(true);
        visual.setContentDescription("Product details: "+p.name);
        symbol.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        iconLabel.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        Button favourite=button(favourites.contains(p.id)?"♥":"♡",Color.rgb(194,44,104),WHITE,0,()->{
            if(!favourites.add(p.id))favourites.remove(p.id);
            prefs.edit().putStringSet(FAVOURITES,new HashSet<>(favourites)).apply();
            render();
        });
        favourite.setTextSize(20);pad(favourite,0,0,0,0);
        favourite.setContentDescription((favourites.contains(p.id)?"Remove from saved: ":"Save: ")+p.name);
        FrameLayout.LayoutParams heart=new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.TOP|Gravity.END);
        heart.setMargins(0,dp(5),dp(5),0);visual.addView(favourite,heart);
        container.addView(visual,new LinearLayout.LayoutParams(-1,dp(128)));addGap(container,8);

        container.addView(text(p.store,11,"Meesho".equals(p.store)?Color.rgb(163,46,105):BLUE,true));
        addGap(container,5);
        TextView name=text(p.name,14,INK,true);name.setMinLines(2);container.addView(name);
        addGap(container,5);container.addView(text("Check price on seller",11,MUTED,false));addGap(container,9);
        Button seller=button("View on "+p.store+" ↗",NAVY,Color.rgb(237,242,255),0,()->openSeller(p));
        seller.setContentDescription("View "+p.name+" on "+p.store);
        seller.setTextSize(12);pad(seller,5,5,5,5);
        container.addView(seller,new LinearLayout.LayoutParams(-1,-2));
        return container;
    }

    private void showDetail(Product p) {
        new AlertDialog.Builder(this).setTitle(p.name)
            .setMessage(p.store+" · "+p.category+"\n\n"+p.description+"\n\nCheck current price, stock, delivery and actual product photos on the marketplace.")
            .setNegativeButton("Close",null)
            .setPositiveButton("View on "+p.store,(dialog,which)->openSeller(p)).show();
    }

    private void showAbout() {
        new AlertDialog.Builder(this).setTitle("About DILLU SHOP")
            .setMessage("Independent shopping discovery app. Not affiliated with Flipkart or Meesho.\n\nThe catalog is bundled locally. No account, checkout, payments, analytics, location collection, or affiliate tracking. Favourites are stored on this device only.\n\nOpening a product leaves DILLU SHOP and is subject to the marketplace’s own terms and privacy policy. Listings may change or be unavailable.")
            .setPositiveButton("Close",null).show();
    }
}
