import 'package:flutter/material.dart';
import 'package:webview_flutter/webview_flutter.dart';

void main()=>runApp(const AS4OfflineIde());

class AS4OfflineIde extends StatefulWidget {
  const AS4OfflineIde({super.key});
  @override State<AS4OfflineIde> createState()=>_AS4OfflineIdeState();
}

class _AS4OfflineIdeState extends State<AS4OfflineIde> {
  late final WebViewController controller;
  String status='Loading bundled offline IDE…';
  @override void initState(){
    super.initState();
    controller=WebViewController()
      ..setJavaScriptMode(JavaScriptMode.unrestricted)
      ..setBackgroundColor(const Color(0xFF10131B))
      ..setNavigationDelegate(NavigationDelegate(
        onPageFinished: (_)=>setState(()=>status='Offline workspace ready'),
        onWebResourceError: (e)=>setState(()=>status='Local asset error: ${e.description}'),
      ))
      ..loadFlutterAsset('assets/ide/index.html');
  }
  @override Widget build(BuildContext context)=>MaterialApp(
    debugShowCheckedModeBanner:false,
    theme:ThemeData.dark(useMaterial3:true),
    home:Scaffold(
      appBar:AppBar(title:const Text('Xdawn AS4 IDE'),actions:[Padding(
        padding:const EdgeInsets.symmetric(horizontal:10),
        child:Center(child:Text(status,style:const TextStyle(fontSize:10))),
      )]),
      body:WebViewWidget(controller:controller),
    ),
  );
}
