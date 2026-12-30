import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.sql.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.imageio.ImageIO;

public class GalleryApp extends JFrame {
    private final Connection db;
    private final JTable table = new JTable();
    private final JTextField id = new JTextField(8), title = new JTextField(20), price = new JTextField(10), type = new JTextField(15), search = new JTextField(20);
    private final JComboBox<String> artist = new JComboBox<>(), exhibition = new JComboBox<>();
    private final JLabel status = new JLabel("Ready");
    private final JComboBox<String> report = new JComboBox<>(new String[]{"Artworks","Artists","Exhibitions","Sales","AvailableArtworks","SalesReport"});
    private boolean testing;
    public GalleryApp(boolean testing) throws Exception {
        super("Art Gallery | Collection Management");
        this.testing = testing;
        Class.forName("org.hsqldb.jdbcDriver");
        db = DriverManager.getConnection("jdbc:hsqldb:file:"+(testing?"test_gallery":"gallery"),"sa","");
        try (ResultSet r=db.getMetaData().getTables(null,null,"ARTISTS",new String[]{"TABLE"})) {
            if (!r.next()) { try (Statement s=db.createStatement()) {
                for(String sql:new String(Files.readAllBytes(Paths.get("Database.sql")),"UTF-8").split(";")) if(!sql.trim().isEmpty()) s.execute(sql.trim());
            }}
        }
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter(){public void windowClosing(WindowEvent e){close();}});
        setSize(1100,700); setLocationRelativeTo(null);
        JPanel root=new JPanel(new BorderLayout(12,12)); root.setBorder(BorderFactory.createEmptyBorder(18,22,18,22)); setContentPane(root);
        JPanel header=new JPanel(new BorderLayout()); header.setBackground(new Color(29,49,58)); header.setBorder(BorderFactory.createEmptyBorder(18,18,18,18));
        JLabel heading=new JLabel("ART GALLERY  /  Collection Management"); heading.setFont(new Font("SansSerif",Font.BOLD,24)); heading.setForeground(Color.WHITE); header.add(heading); root.add(header,BorderLayout.NORTH);
        JPanel center=new JPanel(new BorderLayout(8,8)); root.add(center,BorderLayout.CENTER);
        JPanel filters=new JPanel(new FlowLayout(FlowLayout.LEFT)); filters.add(new JLabel("Browse:")); filters.add(report); filters.add(new JLabel("Artwork title:")); filters.add(search); filters.add(button("Search",()->find())); filters.add(button("Refresh",()->{search.setText("");load();})); center.add(filters,BorderLayout.NORTH);
        table.setRowHeight(25); table.setAutoCreateRowSorter(true); table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); center.add(new JScrollPane(table));
        JPanel bottom=new JPanel(new BorderLayout(8,8)); root.add(bottom,BorderLayout.SOUTH);
        JPanel form=new JPanel(new GridLayout(3,4,8,8)); form.setBorder(BorderFactory.createTitledBorder("Artwork details (new artworks are available for sale)"));
        field(form,"Artwork ID",id); field(form,"Title",title); field(form,"Artist",artist); field(form,"Exhibition",exhibition); field(form,"Price ($)",price); field(form,"Medium / type",type); bottom.add(form,BorderLayout.NORTH);
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.LEFT)); actions.add(button("Add artwork",()->save(false))); actions.add(button("Update selected",()->save(true))); actions.add(button("Delete selected",()->delete())); actions.add(button("Clear form",()->clear())); bottom.add(actions,BorderLayout.CENTER); status.setBorder(BorderFactory.createEmptyBorder(6,4,2,4)); bottom.add(status,BorderLayout.SOUTH);
        fill(artist,"Artists","ArtistID"); fill(exhibition,"Exhibitions","ExhibitionID");
        report.addActionListener(e->safe(()->load())); table.getSelectionModel().addListSelectionListener(e->{if(!e.getValueIsAdjusting()) select();}); load();
    }
    interface Task {void run() throws Exception;}
    private JButton button(String name,Task t){JButton b=new JButton(name);b.addActionListener(e->safe(t));return b;}
    private void safe(Task t){try{t.run();}catch(Exception e){status.setText("Error: "+e.getMessage());if(!testing)JOptionPane.showMessageDialog(this,e.getMessage(),"Unable to complete",JOptionPane.ERROR_MESSAGE);else throw new RuntimeException(e);}}
    private void field(JPanel p,String label,JComponent c){p.add(new JLabel(label));p.add(c);}
    private void fill(JComboBox<String> c,String t,String key)throws SQLException{try(Statement s=db.createStatement();ResultSet r=s.executeQuery("SELECT "+key+", Name FROM "+t+" ORDER BY "+key)){while(r.next())c.addItem(r.getInt(1)+" - "+r.getString(2));}}
    private int key(JComboBox<String> c){return Integer.parseInt(c.getSelectedItem().toString().split(" - ",2)[0]);}
    private void choose(JComboBox<String> c,String k){for(int i=0;i<c.getItemCount();i++)if(c.getItemAt(i).startsWith(k+" - ")){c.setSelectedIndex(i);return;}}
    private void display(ResultSet r)throws SQLException{ResultSetMetaData m=r.getMetaData();DefaultTableModel model=new DefaultTableModel(){public boolean isCellEditable(int r,int c){return false;}};for(int i=1;i<=m.getColumnCount();i++)model.addColumn(m.getColumnLabel(i));while(r.next()){Object[] row=new Object[m.getColumnCount()];for(int i=0;i<row.length;i++)row[i]=r.getObject(i+1);model.addRow(row);}table.setModel(model);status.setText(model.getRowCount()+" records displayed | "+report.getSelectedItem());}
    private void load()throws SQLException{String t=(String)report.getSelectedItem();try(Statement s=db.createStatement();ResultSet r=s.executeQuery("SELECT * FROM "+t)){display(r);}}
    private void find()throws SQLException{report.setSelectedItem("Artworks");try(PreparedStatement p=db.prepareStatement("SELECT * FROM Artworks WHERE UPPER(Title) LIKE ?")){p.setString(1,"%"+search.getText().trim().toUpperCase(java.util.Locale.ROOT)+"%");try(ResultSet r=p.executeQuery()){display(r);}}}
    private void select(){int row=table.getSelectedRow();if(row<0||!"Artworks".equals(report.getSelectedItem())||table.getColumnCount()!=7)return;id.setText(table.getValueAt(row,0).toString());title.setText(table.getValueAt(row,1).toString());choose(artist,table.getValueAt(row,2).toString());choose(exhibition,table.getValueAt(row,3).toString());price.setText(table.getValueAt(row,4).toString());type.setText(table.getValueAt(row,5).toString());}
    private void clear(){table.clearSelection();id.setText("");title.setText("");price.setText("");type.setText("");status.setText("Form cleared");}
    private int selectedId(){int row=table.getSelectedRow();if(row<0||!"Artworks".equals(report.getSelectedItem()))throw new IllegalArgumentException("Select an artwork row first.");return Integer.parseInt(table.getValueAt(row,0).toString());}
    private void save(boolean update)throws Exception{
        int n=Integer.parseInt(id.getText().trim());if(n<=0)throw new IllegalArgumentException("ID must be positive.");if(update&&n!=selectedId())throw new IllegalArgumentException("Do not change the selected artwork ID.");
        java.math.BigDecimal amount=new java.math.BigDecimal(price.getText().trim()).setScale(2,java.math.RoundingMode.UNNECESSARY);
        if(amount.signum()<0||title.getText().trim().isEmpty()||type.getText().trim().isEmpty())throw new IllegalArgumentException("Enter title, medium and a nonnegative price.");
        String sql=update?"UPDATE Artworks SET Title=?, ArtistID=?, ExhibitionID=?, Price=?, Type=? WHERE ArtworkID=? AND Availability='Available'":"INSERT INTO Artworks (Title,ArtistID,ExhibitionID,Price,Type,ArtworkID,Availability) VALUES (?,?,?,?,?,?,'Available')";
        try(PreparedStatement p=db.prepareStatement(sql)){p.setString(1,title.getText().trim());p.setInt(2,key(artist));p.setInt(3,key(exhibition));p.setBigDecimal(4,amount);p.setString(5,type.getText().trim());p.setInt(6,n);if(p.executeUpdate()!=1)throw new SQLException("Only available artworks may be updated.");}
        report.setSelectedItem("Artworks");load();status.setText((update?"Updated":"Added")+" artwork #"+n+" successfully.");
    }
    private void delete()throws Exception{int n=selectedId();if(!testing&&JOptionPane.showConfirmDialog(this,"Delete artwork #"+n+"?","Confirm deletion",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;try(PreparedStatement p=db.prepareStatement("DELETE FROM Artworks WHERE ArtworkID=? AND Availability='Available'")){p.setInt(1,n);if(p.executeUpdate()!=1)throw new SQLException("Only available artworks may be deleted.");}load();clear();status.setText("Deleted artwork #"+n+" successfully.");}
    private void close(){try(Statement s=db.createStatement()){s.execute("SHUTDOWN");}catch(Exception e){System.err.println(e);}dispose();}
    private void capture(String path)throws Exception{validate();paintImmediatelyAll();BufferedImage img=new Robot().createScreenCapture(getBounds());ImageIO.write(img,"png",new File(path));}
    private void paintImmediatelyAll(){((JComponent)getContentPane()).paintImmediately(0,0,getContentPane().getWidth(),getContentPane().getHeight());Toolkit.getDefaultToolkit().sync();}
    private void test()throws Exception{
        for(String t:new String[]{"Artists","Artworks","Exhibitions","Sales","AvailableArtworks","SalesReport"}){report.setSelectedItem(t);load();capture("Database_Screenshots/"+t+".png");}
        report.setSelectedItem("Artworks");clear();id.setText("99");title.setText("Autumn Reflection");price.setText("650.00");type.setText("Painting");save(false);table.scrollRectToVisible(table.getCellRect(table.getRowCount()-1,0,true));capture("Application_Screenshots/01_Insert.png");
        search.setText("Autumn Reflection");find();if(table.getRowCount()!=1)throw new Exception("Search failed");capture("Application_Screenshots/02_Select.png");table.setRowSelectionInterval(0,0);price.setText("725.00");save(true);search.setText("Autumn Reflection");find();table.setRowSelectionInterval(0,0);status.setText("Updated artwork #99 successfully. New price: $725.00");capture("Application_Screenshots/03_Update.png");delete();search.setText("Autumn Reflection");find();if(table.getRowCount()!=0)throw new Exception("Delete failed");status.setText("Deleted artwork #99 successfully. Search confirms zero records.");capture("Application_Screenshots/04_Delete.png");System.out.println("PASS: insert, select, update, delete; all tables and views queried.");close();
    }
    public static void main(String[] args){SwingUtilities.invokeLater(()->{try{UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());boolean test=args.length>0&&args[0].equals("--test");GalleryApp app=new GalleryApp(test);app.setVisible(true);if(test)new Timer(700,e->{((Timer)e.getSource()).stop();try{app.test();System.exit(0);}catch(Exception ex){ex.printStackTrace();System.exit(1);}}).start();}catch(Exception ex){ex.printStackTrace();JOptionPane.showMessageDialog(null,ex.toString());System.exit(1);}});}
}
