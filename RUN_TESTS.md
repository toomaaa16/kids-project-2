# Local test files

The `input` folder contains scripted console input for three local scenarios. Redirect standard output to `output` and standard error to `error`.

Compile first:

```powershell
javac -encoding UTF-8 -d out (Get-ChildItem -Recurse src -Filter *.java).FullName
```

Basic market, search, subscribe and buy test:

```powershell
Get-Content input/basic/bootstrap.in | java -cp out app.BootstrapServer 2000 > output/basic_bootstrap.out 2> error/basic_bootstrap.err
Get-Content input/basic/servent0.in | java -cp out app.ServentMain config/servent0.properties > output/basic_servent0.out 2> error/basic_servent0.err
Get-Content input/basic/servent1.in | java -cp out app.ServentMain config/servent1.properties > output/basic_servent1.out 2> error/basic_servent1.err
Get-Content input/basic/servent2.in | java -cp out app.ServentMain config/servent2.properties > output/basic_servent2.out 2> error/basic_servent2.err
```

Double-buy test:

```powershell
Get-Content input/double_buy/bootstrap.in | java -cp out app.BootstrapServer 2000 > output/double_bootstrap.out 2> error/double_bootstrap.err
Get-Content input/double_buy/servent0.in | java -cp out app.ServentMain config/servent0.properties > output/double_servent0.out 2> error/double_servent0.err
Get-Content input/double_buy/servent1.in | java -cp out app.ServentMain config/servent1.properties > output/double_servent1.out 2> error/double_servent1.err
Get-Content input/double_buy/servent2.in | java -cp out app.ServentMain config/servent2.properties > output/double_servent2.out 2> error/double_servent2.err
```

Failure test:

```powershell
Get-Content input/failure/bootstrap.in | java -cp out app.BootstrapServer 2000 > output/failure_bootstrap.out 2> error/failure_bootstrap.err
Get-Content input/failure/servent0.in | java -cp out app.ServentMain config/servent0.properties > output/failure_servent0.out 2> error/failure_servent0.err
Get-Content input/failure/servent1.in | java -cp out app.ServentMain config/servent1.properties > output/failure_servent1.out 2> error/failure_servent1.err
Get-Content input/failure/servent2.in | java -cp out app.ServentMain config/servent2.properties > output/failure_servent2.out 2> error/failure_servent2.err
```

For the failure test, kill the servent 0 process after it prints `[MARKET-LIST]`. Then wait for weak fail, strong fail and backup takeover in the remaining outputs.
